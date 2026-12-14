package io.eventuate.javaclient.eventdispatcher;

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Finds annotations where Spring's AnnotationUtils.findAnnotation() does, so that event dispatching doesn't depend
// on Spring: on a class, its interfaces and its superclasses, on a method and the methods it overrides, and as a
// meta-annotation of another annotation.
class AnnotationLookup {

  static <A extends Annotation> A findAnnotation(Class<?> clazz, Class<A> annotationType) {
    return findOnClass(clazz, annotationType, new HashSet<>());
  }

  static <A extends Annotation> A findAnnotation(AnnotatedElement element, Class<A> annotationType) {
    if (element instanceof Method)
      return findOnMethod((Method) element, annotationType);
    return findOnElement(element, annotationType, new HashSet<>());
  }

  // The methods of a class and its superclasses, and the default methods of its interfaces, with each overridden
  // method replaced by the most specific declaration, as Spring's ReflectionUtils.getUniqueDeclaredMethods() does
  static List<Method> uniqueDeclaredMethods(Class<?> clazz) {
    List<Method> methods = new ArrayList<>();
    for (Class<?> c = clazz; c != null && c != Object.class; c = c.getSuperclass()) {
      addUnique(methods, Arrays.asList(c.getDeclaredMethods()));
      for (Class<?> i : c.getInterfaces())
        addUnique(methods, Arrays.stream(i.getMethods()).filter(Method::isDefault).toList());
    }
    return methods;
  }

  private static void addUnique(List<Method> methods, List<Method> candidates) {
    for (Method candidate : candidates)
      if (!candidate.isBridge() && methods.stream().noneMatch(method -> sameSignature(method, candidate)))
        methods.add(candidate);
  }

  private static boolean sameSignature(Method m1, Method m2) {
    return m1.getName().equals(m2.getName()) && Arrays.equals(m1.getParameterTypes(), m2.getParameterTypes());
  }

  private static <A extends Annotation> A findOnClass(Class<?> clazz, Class<A> annotationType, Set<Class<?>> visited) {
    if (clazz == null || clazz == Object.class || !visited.add(clazz))
      return null;
    A annotation = findOnElement(clazz, annotationType, new HashSet<>());
    if (annotation != null)
      return annotation;
    for (Class<?> i : clazz.getInterfaces()) {
      annotation = findOnClass(i, annotationType, visited);
      if (annotation != null)
        return annotation;
    }
    return findOnClass(clazz.getSuperclass(), annotationType, visited);
  }

  private static <A extends Annotation> A findOnMethod(Method method, Class<A> annotationType) {
    A annotation = findOnElement(method, annotationType, new HashSet<>());
    if (annotation != null)
      return annotation;
    return findOnOverriddenMethods(method.getDeclaringClass(), method, annotationType, new HashSet<>());
  }

  private static <A extends Annotation> A findOnOverriddenMethods(Class<?> clazz, Method method, Class<A> annotationType, Set<Class<?>> visited) {
    List<Class<?>> supertypes = new ArrayList<>(Arrays.asList(clazz.getInterfaces()));
    supertypes.add(clazz.getSuperclass());
    for (Class<?> supertype : supertypes) {
      if (supertype == null || supertype == Object.class || !visited.add(supertype))
        continue;
      try {
        Method overridden = supertype.getDeclaredMethod(method.getName(), method.getParameterTypes());
        if (!Modifier.isPrivate(overridden.getModifiers())) {
          A annotation = findOnElement(overridden, annotationType, new HashSet<>());
          if (annotation != null)
            return annotation;
        }
      } catch (NoSuchMethodException e) {
        // The supertype doesn't declare it, but its own supertypes may
      }
      A annotation = findOnOverriddenMethods(supertype, method, annotationType, visited);
      if (annotation != null)
        return annotation;
    }
    return null;
  }

  // Directly present, or present on one of the element's annotations
  private static <A extends Annotation> A findOnElement(AnnotatedElement element, Class<A> annotationType, Set<Class<?>> visitedAnnotations) {
    A annotation = element.getDeclaredAnnotation(annotationType);
    if (annotation != null)
      return annotation;
    for (Annotation candidate : element.getDeclaredAnnotations()) {
      Class<? extends Annotation> candidateType = candidate.annotationType();
      if (!candidateType.getName().startsWith("java.lang.annotation.") && visitedAnnotations.add(candidateType)) {
        annotation = findOnElement(candidateType, annotationType, visitedAnnotations);
        if (annotation != null)
          return annotation;
      }
    }
    return null;
  }
}
