/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.serialization;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InvalidClassException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputFilter.Status;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.Serializable;
import java.io.UncheckedIOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;

public class ModelSerializerTest {

  private static final class UnallowedSerializable implements Serializable {

    private static final long serialVersionUID = 1L;
  }

  private static final class Failing implements Serializable {

    private static final long serialVersionUID = 1L;

    private final boolean overflow;

    Failing(final boolean overflow) {
      this.overflow = overflow;
    }

    private void readObject(final ObjectInputStream in) throws IOException, ClassNotFoundException {
      in.defaultReadObject();
      if (overflow) {
        throw new StackOverflowError();
      }
      throw new IllegalStateException("Corrupt");
    }
  }

  private static final class JvmRejected implements Serializable {

    private static final long serialVersionUID = 1L;
  }

  private static final String ALLOW_ALL = ".*";

  private static final Predicate<String> DENY_CLASSES = new DeniedClassesFilter();

  @Test
  public void hostLookupClassesDenied() {
    final DeserializationPolicy policy = DeserializationPolicy.allowing();
    for (final String className :
        new String[] {
          "java.net.URL",
          "java.net.InetAddress",
          "java.net.Inet4Address",
          "java.net.Inet6Address",
          "java.net.InetSocketAddress",
          "[Ljava.net.URL;"
        }) {
      assertThat(className, policy.permits(className), is(false));
    }
    assertThat(policy.permits("java.net.URI"), is(true));
  }

  @Test
  public void allowedClassNames() {
    final Predicate<String> allowedClasses = new AllowedClassesFilter();
    for (final String className :
        new String[] {
          "java.lang.String",
          "java.util.ArrayList",
          "java.util.concurrent.ConcurrentHashMap",
          "java.sql.Timestamp",
          "java.math.BigDecimal",
          "java.time.LocalDate",
          "java.net.URI",
          "[Ljava.lang.String;",
          "[B",
          "[C"
        }) {
      assertThat(className, allowedClasses.test(className), is(true));
    }
  }

  @Test
  public void allowedClassNamesBlank() {
    final Predicate<String> allowedClasses = new AllowedClassesFilter();
    assertThat(allowedClasses.test(null), is(false));
    assertThat(allowedClasses.test(""), is(false));
    assertThat(allowedClasses.test("  "), is(false));
  }

  @Test
  public void allowedConcurrentClassesAreRead() {
    final ConcurrentHashMap<String, String> map = new ConcurrentHashMap<>();
    map.put("a", "b");
    final ConcurrentHashMap<String, String> result =
        (ConcurrentHashMap<String, String>) read(serialize(map), ALLOW_ALL);
    assertThat(result.get("a"), is("b"));
  }

  @Test
  public void customAllowedClassNameIsRead() {
    final Serializable result =
        read(
            serialize(new UnallowedSerializable()),
            Pattern.quote(UnallowedSerializable.class.getName()));
    assertThat(result instanceof UnallowedSerializable, is(true));
  }

  @Test
  public void denialWinsOverAllowPatterns() {
    assertThrows(ExecutionRuntimeException.class, () -> read(serialize(Level.INFO), ALLOW_ALL));
    assertThrows(
        ExecutionRuntimeException.class,
        () -> read(serialize(new Level[] {Level.INFO}), ALLOW_ALL));
  }

  @Test
  public void deniedArrayComponents() {
    assertThat(DENY_CLASSES.test("[Ljava.util.logging.Level;"), is(true));
    assertThat(DENY_CLASSES.test("[[Ljava.lang.Thread;"), is(true));
  }

  @Test
  public void deniedPrefixes() {
    assertThat(DENY_CLASSES.test("java.lang.reflect.Method"), is(true));
    assertThat(DENY_CLASSES.test("java.lang.invoke.MethodHandle"), is(true));
    assertThat(DENY_CLASSES.test("java.lang.ref.SoftReference"), is(true));
    assertThat(DENY_CLASSES.test("java.lang.module.ModuleDescriptor"), is(true));
    assertThat(DENY_CLASSES.test("java.lang.foreign.Arena"), is(true));
    assertThat(DENY_CLASSES.test("java.lang.management.ManagementFactory"), is(true));
    assertThat(DENY_CLASSES.test("java.util.logging.Level"), is(true));
    assertThat(DENY_CLASSES.test("java.util.prefs.Preferences"), is(true));
  }

  @Test
  public void deniedTypes() {
    for (final String className :
        new String[] {
          "java.lang.Class",
          "java.lang.System",
          "java.lang.ProcessBuilder",
          "java.lang.Process",
          "java.lang.Runtime",
          "java.lang.Thread",
          "java.lang.ThreadGroup",
          "java.lang.ClassLoader",
          "java.lang.ThreadLocal",
          "java.lang.InheritableThreadLocal",
          "java.util.ServiceLoader",
          "java.util.Timer",
          "java.util.TimerTask",
          "java.net.Socket",
          "java.net.ServerSocket",
          "java.net.DatagramSocket",
          "java.util.concurrent.ThreadPoolExecutor",
          "java.util.concurrent.ScheduledThreadPoolExecutor",
          "java.util.concurrent.ForkJoinPool",
          "java.util.concurrent.FutureTask",
          "java.util.concurrent.CompletableFuture"
        }) {
      assertThat(className, DENY_CLASSES.test(className), is(true));
    }
  }

  @Test
  public void notAllowedClassNames() {
    final Predicate<String> allowedClasses = new AllowedClassesFilter();
    for (final String className :
        new String[] {
          "com.example.Foo",
          "schemacrawler.schema.Catalog",
          "javax.sql.DataSource",
          "java.io.File",
          "[I",
          "[Lcom.example.Foo;"
        }) {
      assertThat(className, allowedClasses.test(className), is(false));
    }
  }

  @Test
  public void notAllowedIsRejected() {
    assertThrows(
        ExecutionRuntimeException.class, () -> read(serialize(new UnallowedSerializable())));
  }

  @Test
  public void notDenied() {
    assertThat(DENY_CLASSES.test("java.lang.Threading"), is(false));
    assertThat(DENY_CLASSES.test("java.lang.Thread$State"), is(false));
    assertThat(DENY_CLASSES.test("java.lang.reflection.Foo"), is(false));
    assertThat(DENY_CLASSES.test("java.util.concurrent.ConcurrentHashMap"), is(false));
    assertThat(DENY_CLASSES.test("[Ljava.lang.String;"), is(false));
    assertThat(DENY_CLASSES.test("[B"), is(false));
  }

  @Test
  public void nullPatternsAreRejected() {
    assertThrows(NullPointerException.class, () -> DeserializationPolicy.allowing((String[]) null));
    assertThrows(NullPointerException.class, () -> serializer(null));
  }

  @Test
  public void forgedArrayLengthIsRejected() throws IOException {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    serializer(DeserializationPolicy.allowing()).write(new Object[1], out);
    final byte[] bytes = out.toByteArray();
    // The length is just before the only element, which is a one byte null
    ByteBuffer.wrap(bytes).putInt(bytes.length - 5, Integer.MAX_VALUE);

    final ExecutionRuntimeException exception =
        assertThrows(
            ExecutionRuntimeException.class,
            () -> read(new ByteArrayInputStream(bytes), ALLOW_ALL));

    assertThat(exception.getCause(), instanceOf(InvalidClassException.class));
  }

  @Test
  public void corruptInputFailsTheSameWay() {
    final ExecutionRuntimeException runtime =
        assertThrows(
            ExecutionRuntimeException.class, () -> read(serialize(new Failing(false)), ALLOW_ALL));
    assertThat(runtime.getCause(), instanceOf(IllegalStateException.class));

    final ExecutionRuntimeException overflow =
        assertThrows(
            ExecutionRuntimeException.class, () -> read(serialize(new Failing(true)), ALLOW_ALL));
    assertThat(overflow.getCause(), instanceOf(StackOverflowError.class));
  }

  @Test
  public void jvmFilterStillApplies() {
    // The filter for the JVM can be set only once, so it rejects only a class of this test
    assumeTrue(ObjectInputFilter.Config.getSerialFilter() == null);
    ObjectInputFilter.Config.setSerialFilter(
        info -> info.serialClass() == JvmRejected.class ? Status.REJECTED : Status.UNDECIDED);

    assertThrows(
        ExecutionRuntimeException.class, () -> read(serialize(new JvmRejected()), ALLOW_ALL));
  }

  @Test
  public void unreadableModelsAreNotWritten() {
    final ModelSerializer<Serializable> serializer =
        serializer(DeserializationPolicy.allowing(ALLOW_ALL));

    final UncheckedIOException unpermitted =
        assertThrows(
            UncheckedIOException.class,
            () ->
                serializer(DeserializationPolicy.allowing())
                    .write(new int[1], OutputStream.nullOutputStream()));
    assertThat(unpermitted.getMessage(), containsString("[I"));

    for (final Serializable tooLarge :
        new Serializable[] {
          new byte[5_000_001], new ArrayList<>(Collections.nCopies(5_000_001, "a"))
        }) {
      final UncheckedIOException exception =
          assertThrows(
              UncheckedIOException.class,
              () -> serializer.write(tooLarge, OutputStream.nullOutputStream()));
      assertThat(exception.getMessage(), containsString("More than 5000000 elements"));
    }
  }

  @Test
  public void proxyIsRejected() {
    final InvocationHandler handler = (InvocationHandler & Serializable) (p, m, args) -> null;
    final Serializable proxy =
        (Serializable)
            Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {Serializable.class, Runnable.class},
                handler);

    final ExecutionRuntimeException exception =
        assertThrows(ExecutionRuntimeException.class, () -> read(serialize(proxy), ALLOW_ALL));

    assertThat(exception.getCause().getMessage(), containsString("Dynamic proxies"));
  }

  private Serializable read(final InputStream in, final String... classNamePatterns) {
    return serializer(DeserializationPolicy.allowing(classNamePatterns)).read(in);
  }

  private InputStream serialize(final Serializable object) {
    // Written directly, since the serializer refuses to write what cannot be read
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    try (final ObjectOutputStream objectOut = new ObjectOutputStream(out)) {
      objectOut.writeObject(object);
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
    return new ByteArrayInputStream(out.toByteArray());
  }

  private ModelSerializer<Serializable> serializer(final DeserializationPolicy policy) {
    return new ModelSerializer<>(Serializable.class, policy) {};
  }
}
