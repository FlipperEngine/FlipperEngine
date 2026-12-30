#include <jvmti.h>
#include <jni.h>
#include "H.h"
/* Loaded before the client. Defines H in the system class loader and calls H.install(). Any failure is swallowed so the game is never harmed. */
JNIEXPORT jint JNICALL Agent_OnAttach(JavaVM* vm, char* options, void* reserved){
  JNIEnv* env = 0;
  if((*vm)->GetEnv(vm,(void**)&env,JNI_VERSION_1_6)!=JNI_OK || !env) return 0;
  jclass cl=(*env)->FindClass(env,"java/lang/ClassLoader");
  if((*env)->ExceptionCheck(env)||!cl){ (*env)->ExceptionClear(env); return 0; }
  jmethodID g=(*env)->GetStaticMethodID(env,cl,"getSystemClassLoader","()Ljava/lang/ClassLoader;");
  if((*env)->ExceptionCheck(env)||!g){ (*env)->ExceptionClear(env); return 0; }
  jobject loader=(*env)->CallStaticObjectMethod(env,cl,g);
  if((*env)->ExceptionCheck(env)||!loader){ (*env)->ExceptionClear(env); return 0; }
  jclass h=(*env)->DefineClass(env,"H",loader,(const jbyte*)H_CLASS,H_LEN);
  if((*env)->ExceptionCheck(env)||!h){ (*env)->ExceptionClear(env); return 0; }
  jmethodID m=(*env)->GetStaticMethodID(env,h,"install","()V");
  if((*env)->ExceptionCheck(env)||!m){ (*env)->ExceptionClear(env); return 0; }
  (*env)->CallStaticVoidMethod(env,h,m);
  if((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
  return 0;
}
JNIEXPORT jint JNICALL Agent_OnLoad(JavaVM* vm, char* o, void* r){ return 0; }
JNIEXPORT void JNICALL Agent_OnUnload(JavaVM* vm){}
