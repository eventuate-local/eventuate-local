package io.eventuate.javaclient.eventdispatcher;

import io.eventuate.Event;
import io.eventuate.EventEntity;
import io.eventuate.EventHandlerMethod;
import io.eventuate.EventSubscriber;
import org.junit.jupiter.api.Test;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

public class AnnotationLookupTest {

  @EventEntity(entity = "Account")
  interface AccountEvent extends Event {
  }

  interface AccountDebitEvent extends AccountEvent {
  }

  static class AccountOpenedEvent implements AccountEvent {
  }

  static class AccountDebitedEvent implements AccountDebitEvent {
  }

  @EventEntity(entity = "Customer")
  static class CustomerEvent implements Event {
  }

  static class CustomerCreatedEvent extends CustomerEvent {
  }

  static class UnannotatedEvent implements Event {
  }

  @Test
  public void shouldFindEventEntityOnTheClass() {
    assertEquals("Customer", AnnotationLookup.findAnnotation(CustomerEvent.class, EventEntity.class).entity());
  }

  @Test
  public void shouldFindEventEntityOnAnImplementedInterface() {
    assertEquals("Account", AnnotationLookup.findAnnotation(AccountOpenedEvent.class, EventEntity.class).entity());
  }

  @Test
  public void shouldFindEventEntityOnASuperinterface() {
    assertEquals("Account", AnnotationLookup.findAnnotation(AccountDebitedEvent.class, EventEntity.class).entity());
  }

  @Test
  public void shouldFindEventEntityOnASuperclass() {
    assertEquals("Customer", AnnotationLookup.findAnnotation(CustomerCreatedEvent.class, EventEntity.class).entity());
  }

  @Test
  public void shouldNotFindAMissingEventEntity() {
    assertNull(AnnotationLookup.findAnnotation(UnannotatedEvent.class, EventEntity.class));
  }

  @EventSubscriber(id = "base")
  static class BaseSubscriber {
    @EventHandlerMethod
    public void inherited() {
    }

    @EventHandlerMethod
    public void overridden() {
    }

    public void notAHandler() {
    }
  }

  @Retention(RetentionPolicy.RUNTIME)
  @EventHandlerMethod
  @interface CustomEventHandlerMethod {
  }

  interface HandlerInterface {
    @EventHandlerMethod
    void fromInterface();
  }

  static class Subscriber extends BaseSubscriber implements HandlerInterface {
    @EventHandlerMethod
    private Object handlerField;

    private Object notAHandlerField;

    @Override
    public void overridden() {
    }

    @Override
    public void fromInterface() {
    }

    @CustomEventHandlerMethod
    public void metaAnnotated() {
    }
  }

  @Test
  public void shouldFindEventSubscriberOnASuperclass() {
    assertEquals("base", AnnotationLookup.findAnnotation(Subscriber.class, EventSubscriber.class).id());
  }

  @Test
  public void shouldFindTheEventHandlerMethodsOnceEach() {
    List<String> handlers = AnnotationLookup.uniqueDeclaredMethods(Subscriber.class).stream()
            .filter(method -> AnnotationLookup.findAnnotation(method, EventHandlerMethod.class) != null)
            .map(Method::getName)
            .sorted()
            .collect(Collectors.toList());

    assertEquals(List.of("fromInterface", "inherited", "metaAnnotated", "overridden"), handlers);
  }

  @Test
  public void shouldUseTheMostSpecificDeclarationOfAnOverriddenMethod() {
    Method overridden = AnnotationLookup.uniqueDeclaredMethods(Subscriber.class).stream()
            .filter(method -> method.getName().equals("overridden"))
            .collect(Collectors.toList()).get(0);

    assertEquals(Subscriber.class, overridden.getDeclaringClass());
  }

  @Test
  public void shouldFindAnnotatedFields() throws NoSuchFieldException {
    Field handlerField = Subscriber.class.getDeclaredField("handlerField");
    Field notAHandlerField = Subscriber.class.getDeclaredField("notAHandlerField");

    assertNotNull(AnnotationLookup.findAnnotation(handlerField, EventHandlerMethod.class));
    assertNull(AnnotationLookup.findAnnotation(notAHandlerField, EventHandlerMethod.class));
  }
}
