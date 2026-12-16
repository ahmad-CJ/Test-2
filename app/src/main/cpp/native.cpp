#include <jni.h>
#include <unistd.h>
#include <string>
extern "C" int dwg2dxf_main(int, char **);

extern "C" JNIEXPORT jint JNICALL
Java_com_cadview_app_Native_dwgToDxf(JNIEnv *env, jobject, jstring in, jstring out) {
    const char *i = env->GetStringUTFChars(in, nullptr);
    const char *o = env->GetStringUTFChars(out, nullptr);
    std::string si(i), so(o);
    char *argv[] = {(char *)"dwg2dxf", (char *)"-y", (char *)"-o", (char *)so.c_str(), (char *)si.c_str(), nullptr};
    optind = 1;  // reset getopt state between calls
    int r = dwg2dxf_main(5, argv);
    env->ReleaseStringUTFChars(in, i);
    env->ReleaseStringUTFChars(out, o);
    return r;
}
