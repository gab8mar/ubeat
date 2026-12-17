#ifndef UBEAT_LAME_CONFIG_H
#define UBEAT_LAME_CONFIG_H

#include <stdint.h>

#define STDC_HEADERS 1
#define HAVE_STDINT_H 1
#define HAVE_INTTYPES_H 1
#define HAVE_LIMITS_H 1
#define HAVE_STDLIB_H 1
#define HAVE_STRING_H 1
#define HAVE_MEMORY_H 1
#define HAVE_UNISTD_H 1
#define HAVE_MEMCPY 1
#define HAVE_ERRNO_H 1
#define HAVE_FCNTL_H 1
#define HAVE_SYS_TYPES_H 1
#define TIME_WITH_SYS_TIME 1

typedef float ieee754_float32_t;
typedef double ieee754_float64_t;
#define HAVE_IEEE754_FLOAT32_T 1
#define HAVE_IEEE754_FLOAT64_T 1
#define TAKEHIRO_IEEE754_HACK 1
#define USE_FAST_LOG 1

#define SIZEOF_SHORT 2
#define SIZEOF_INT 4
#ifdef __LP64__
#define SIZEOF_LONG 8
#else
#define SIZEOF_LONG 4
#endif
#define SIZEOF_LONG_LONG 8
#define SIZEOF_FLOAT 4
#define SIZEOF_DOUBLE 8

#ifndef PACKAGE
#define PACKAGE "lame"
#endif
#ifndef VERSION
#define VERSION "3.100"
#endif

#endif
