package com.ncm;

import com.tngtech.archunit.core.domain.JavaMethod;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import org.springframework.security.access.prepost.PreAuthorize;

/** What an endpoint calls inside the app, for the build tests about every endpoint. */
final class EndpointCalls {

  private EndpointCalls() {}

  static String nameOf(JavaMethod endpoint) {
    return endpoint.getOwner().getSimpleName() + "." + endpoint.getName();
  }

  /** The access rules of the service methods that the endpoint calls itself. */
  static List<String> accessRulesOf(JavaMethod endpoint) {
    return calledMethods(endpoint).stream()
        .flatMap(method -> method.tryGetAnnotationOfType(PreAuthorize.class).stream())
        .map(PreAuthorize::value)
        .toList();
  }

  /** Follows the calls, because a record is written where the change is saved. */
  static boolean reaches(JavaMethod endpoint, Predicate<JavaMethod> target) {
    Set<JavaMethod> seen = new HashSet<>();
    Deque<JavaMethod> open = new ArrayDeque<>(List.of(endpoint));
    while (!open.isEmpty()) {
      JavaMethod method = open.pop();
      if (target.test(method)) {
        return true;
      }
      calledMethods(method).stream().filter(seen::add).forEach(open::push);
    }
    return false;
  }

  private static List<JavaMethod> calledMethods(JavaMethod method) {
    return method.getMethodCallsFromSelf().stream()
        .filter(call -> call.getTargetOwner().getPackageName().startsWith("com.ncm.app"))
        .flatMap(call -> call.getTarget().resolveMember().stream())
        .toList();
  }
}
