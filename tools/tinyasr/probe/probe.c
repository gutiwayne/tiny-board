// Host tool: transcribes raw 16 kHz float audio. Usage: probe asr vad session|file lang beam threads files...
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include "tinyasr.h"

static double now(void) {
    struct timespec t;
    clock_gettime(CLOCK_MONOTONIC, &t);
    return t.tv_sec + t.tv_nsec / 1e9;
}

int main(int argc, char **argv) {
    char err[512] = "";
    if (argc < 8) return 2;
    tinyasr_models *m = tinyasr_load_file(argv[1], argv[2], err, sizeof err);
    if (!m) { fprintf(stderr, "%s\n", err); return 1; }
    tinyasr_set_threads(m, atoi(argv[6]));
    for (int i = 7; i < argc; i++) {
        FILE *f = fopen(argv[i], "rb");
        fseek(f, 0, SEEK_END);
        size_t n = ftell(f) / sizeof(float);
        rewind(f);
        float *pcm = malloc(n * sizeof(float));
        if (fread(pcm, sizeof(float), n, f) != n) return 1;
        fclose(f);
        double t0 = now();
        printf("{\"file\":\"%s\",\"audio\":%.2f,\"events\":[", argv[i], n / 16000.0);
        if (!strcmp(argv[3], "session")) {
            tinyasr_session *s = tinyasr_session_new(m, argv[4], NULL, atoi(argv[5]), 0, err, sizeof err);
            if (!s) { fprintf(stderr, "%s\n", err); return 1; }
            for (size_t p = 0; p < n; p += 16000) printf("%s,", tinyasr_session_push(s, pcm + p, n - p < 16000 ? n - p : 16000));
            printf("%s", tinyasr_session_finish(s));
            tinyasr_session_free(s);
        } else {
            tinyasr_file *s = tinyasr_file_new(m, argv[4], atoi(argv[5]), err, sizeof err);
            if (!s) { fprintf(stderr, "%s\n", err); return 1; }
            const char *w;
            tinyasr_file_push(s, pcm, n);
            tinyasr_file_finish(s);
            while ((w = tinyasr_file_next(s))) printf("%s,", w);
            printf("[]");
            tinyasr_file_free(s);
        }
        printf("],\"seconds\":%.3f}\n", now() - t0);
        free(pcm);
    }
    tinyasr_free(m);
    return 0;
}
