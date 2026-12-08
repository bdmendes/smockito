package com.bdmendes.smockito

import com.bdmendes.smockito.Smockito.SmockitoException.*
import com.bdmendes.smockito.SmockitoSpec.*
import org.mockito.Mockito
import org.mockito.exceptions.base.MockitoException
import scala.annotation.targetName
import scala.annotation.unused
import scala.compiletime.summonFrom
import scala.compiletime.testing.typeChecks
import scala.concurrent.Await
import scala.concurrent.ExecutionContext
import scala.concurrent.Future
import scala.concurrent.duration.DurationInt

class SmockitoSpec extends munit.FunSuite with Smockito:

  inline def isSubtypeOf[A, B] =
    summonFrom:
      case _: (A <:< B) =>
        true
      case _ =>
        false

  test("wrap a raw Mockito mock"):
    val repository = mock[Repository[User]]

    abstract class Calculator:
      def step(a: Int, b: Int, c: Int, d: Int): Int

    val calc =
      mock[Calculator].on(it.step):
        case (a, _, _, _) =>
          a

    val calc2 = mock[Calculator].on(it.step)(_.a)

    val calc3 =
      mock[Calculator].on(it.step):
        case (a = a) =>
          a

    // A Mock[T] is implicitly a `T`, so one can use Mockito methods on it.
    // Note that we use the `doReturn.when` style instead of the `when.thenReturn`
    // since the latter would call the method and trigger our default exception.
    Mockito.doReturn(mockUsers).when(repository).get
    Mockito.doReturn(true).when(repository).exists("bdmendes")

    val service = Service(repository)

    assertEquals(
      service.getWith(_.username.contains("mendes")).toSet,
      Set(User("bdmendes"), User("apmendes"))
    )
    assert(service.exists("bdmendes"))

    Mockito.verify(repository).exists("bdmendes")

    // Subtyping is essential to make mocks work as the real type.
    assert(isSubtypeOf[Mock[User], User])
    assert(isSubtypeOf[Mock[Repository[User]], Repository[User]])
    assert(!isSubtypeOf[Mock[User], String])
    assert(!isSubtypeOf[Mock[User], Repository[User]])
    assert(!isSubtypeOf[Mock[Repository[User]], User])

    // Covariance is important for the same reason.
    val _: Mock[Repository[User]] = mock[FancyRepository[User]]

  test("wrap a raw Mockito spy"):
    val repository = spy(realRepository)

    assert(repository.exists("bdmendes"))

    Mockito.verify(repository).exists("bdmendes")

    // A Spy[T] is also a Mock[T], so subtyping works as expected.
    assert(isSubtypeOf[Spy[User], User])
    assert(isSubtypeOf[Spy[User], Mock[User]])
    assert(isSubtypeOf[Spy[Repository[User]], Repository[User]])
    assert(isSubtypeOf[Spy[Repository[User]], Mock[Repository[User]]])

    // Covariance is important for the same reason as in Mock.
    val _: Spy[Repository[User]] = spy(realRepository)

  test("throw by default on unstubbed methods"):
    val repository = mock[Repository[User]]

    intercept[UnstubbedMethod]:
      val _ = repository.name

    intercept[UnstubbedMethod]:
      val _ = repository.get

    intercept[UnstubbedMethod]:
      val _ = repository.getWith("dummy1", "dummy2")

    // Except `toString`, so that mocks can be described, such as in other mocks' errors.
    val user = mock[User]
    assertEquals(user.toString, "Mock[User]")

    val error = intercept[UnstubbedMethod](repository.contains(user))
    assert(error.getMessage.endsWith("was called with arguments: (Mock[User])."))

  test("set up method stubs on values"):
    var counter = 0
    val repository =
      mock[Repository[User]].on(it.longName): _ =>
        counter += 1
        "database"

    assert(!typeChecks("repository.on(it.longName)(_ => 2)"))

    assertEquals(repository.longName, "database")
    assertEquals(counter, 1)

    // It's worth to note that even values always trigger a method stub.
    assertEquals(repository.longName, "database")
    assertEquals(counter, 2)

  test("set up method stubs on methods with 0 parameters"):
    val repository = mock[Repository[User]].on(() => it.get)(_ => mockUsers)

    assert(typeChecks("repository.on(() => it.get)(_ => List.empty)"))
    assert(!typeChecks("repository.on(() => it.get)(List.empty)"))
    assert(!typeChecks("repository.on(it.get)(_ => List.empty)"))

    assertEquals(repository.get, mockUsers)

  test("set up method stubs on methods with 1 parameter"):
    val repository =
      mock[Repository[User]].on(it.exists):
        case name if name.endsWith("mendes") =>
          true

    assert(typeChecks("repository.on(it.exists)(_.startsWith(\"bdmendes\"))"))
    assert(typeChecks("repository.on(it.exists) { case \"bdmendes\" => true }"))
    assert(typeChecks("repository.on(it.exists) { _ => true }"))
    assert(!typeChecks("repository.on(it.exists)(println)"))
    assert(!typeChecks("repository.on(it.exists) { case \"bdmendes\" => 1 }"))
    assert(!typeChecks("repository.on(it.exists) { case 1 => \"bdmendes\" }"))
    assert(!typeChecks("repository.on(it.exists) { case 1 => \"bdmendes\" }"))

    assertEquals(repository.exists("bdmendes"), true)
    intercept[UnexpectedArguments](repository.exists("spider"))

  test("set up method stubs on methods with 2 parameters"):
    val repository =
      mock[Repository[User]].on(it.getWith): (start, end) =>
        mockUsers.filter(u => u.username.startsWith(start) && u.username.endsWith(end))

    assert(typeChecks("repository.on(it.getWith){ case (\"bd\", \"mendes\") => List.empty }"))
    assert(!typeChecks("repository.on(it.getWith){ case (\"bd\", \"mendes\") => true }"))
    assert(!typeChecks("repository.on(it.getWith){ case (\"bd\", 1) => List.empty }"))
    assert(!typeChecks("repository.on(it.getWith){ case (\"bd\", \"mendes\") => List(1) }"))

    assertEquals(repository.getWith("bd", ""), List(User("bdmendes")))
    assertEquals(repository.getWith("", "mendes"), List(User("bdmendes"), User("apmendes")))

  test("set up method stubs on methods with 2 parameters, via parameter names"):
    val repository =
      mock[Repository[User]].on(it.getWith): args =>
        mockUsers.filter(u =>
          u.username.startsWith(args.startsWith) && u.username.endsWith(args.endsWith)
        )

    assertEquals(repository.getWith("bd", ""), List(User("bdmendes")))
    assertEquals(repository.getWith("", "mendes"), List(User("bdmendes"), User("apmendes")))

  test("set up method stubs on curried methods"):
    val repository =
      mock[Repository[User]].on(it.getWithCurried(_: String)(_: String)): (start, end) =>
        mockUsers.filter(u => u.username.startsWith(start) && u.username.endsWith(end))

    assertEquals(repository.getWithCurried("bd")(""), List(User("bdmendes")))
    assertEquals(repository.getWithCurried("")("mendes"), List(User("bdmendes"), User("apmendes")))

  test("set up method stubs on methods with contextual parameters"):
    val repository =
      mock[Repository[User]].on(it.greet(_: Boolean)(using _: User)): (_, user) =>
        s"Hello, ${user.username}!"

    assertEquals(repository.greet(false)(using User("bdmendes")), "Hello, bdmendes!")

  test("set up method stubs on methods with context bounds"):
    trait Encoder[A]:
      def encode(value: A): String

    trait Service:
      def encode[A: Encoder](value: A): String

    given Encoder[Int]:
      def encode(value: Int): String = value.toString

    val service =
      mock[Service].on(it.encode[Int](_: Int)(using _: Encoder[Int])): (value, encoder) =>
        encoder.encode(value)

    assertEquals(service.encode(42), "42")

  test("set up method stubs on methods with by-name parameters"):
    val repository = mock[Repository[User]].on(it.hasCount(_: Int))(_ % 2 == 0)

    assert(repository.hasCount(0))
    assert(!repository.hasCount(1))

  test("set up method stubs on methods with by-name parameters containing nullary functions"):
    trait Foo:
      def bar(f: => () => Int): Int

    val foo = mock[Foo].on(it.bar(_: (() => Int)))(f => f())

    assertEquals(foo.bar(() => 1), 1)

  test("set up method stubs on methods with by-name array parameters"):
    trait Store:
      def save(key: String, entries: => Array[String]): Int

    val store = mock[Store].on(it.save(_: String, _: Array[String]))((_, entries) => entries.length)

    assertEquals(store.save("key", Array("entry", "other")), 2)

  test("set up method stubs on methods with variable arguments"):
    val repository =
      mock[Repository[User]].on(it.containsOneOf(_*)): names =>
        names.contains("bdmendes")

    assert(repository.containsOneOf("bdmendes", "apmendes"))
    assert(!repository.containsOneOf("fernandorego", "apmendes"))

  test("set up method stubs on overloaded methods"):
    val repository = mock[Repository[User]].on(it.contains(_: String))(_ => true)

    assert(repository.contains("bdmendes"))

    intercept[UnstubbedMethod]:
      val _ = repository.contains(mockUsers.head)

  test("set up method stubs on polymorphic methods"):
    val repository =
      mock[Repository[User]].on(it.tag(_: List[User])): x =>
        (x, x.map(u => s"t_${u.username}"))

    val (users, tags) = repository.tag(mockUsers)

    assertEquals(users, mockUsers)
    assertEquals(tags, List("t_bdmendes", "t_apmendes", "t_sirze01", "t_fernandorego"))

    // One cannot stub against multiple types.
    intercept[ClassCastException]:
      repository.tag(List("a", "b", "c"))

  test("disallow inspecting calls on values"):
    val repository = mock[Repository[String]].on(it.longName)(_ => "database")

    val _ = repository.times(it.longName)

    assert(!typeChecks("repository.calls(it.longName)"))

  test("disallow inspecting calls on methods with 0 parameters"):
    val repository = mock[Repository[String]].on(() => it.get)(_ => List.empty)

    val _ = repository.times(() => it.get)

    assert(!typeChecks("repository.calls(() => it.get)"))

  test("inspect calls on methods with 1 parameter"):
    val repository = mock[Repository[String]].on(it.exists)(_ == "bdmendes")

    assertEquals(repository.calls(it.exists), List.empty)

    assert(repository.exists("bdmendes"))
    assert(!repository.exists("apmendes"))

    assertEquals(repository.calls(it.exists), List("bdmendes", "apmendes"))

  test("inspect calls on methods with 2 parameters"):
    val repository =
      mock[Repository[User]].on(it.getWith):
        case ("bd", end) =>
          mockUsers.filter(u => u.username.startsWith("bd") && u.username.endsWith(end))

    assertEquals(repository.getWith("bd", "mendes"), List(User("bdmendes")))
    assertEquals(repository.getWith("bd", ""), List(User("bdmendes")))

    assertEquals(repository.calls(it.getWith), List(("bd", "mendes"), ("bd", "")))

    intercept[UnexpectedArguments]:
      val _ = repository.getWith("jose", "mendes")

  test("inspect calls on methods with 2 parameters, extracting by parameter names"):
    val repository =
      mock[Repository[User]].on(it.getWith):
        case (startsWith = "bd", endsWith = "") =>
          mockUsers.filter(u => u.username.startsWith("bd"))

    assertEquals(repository.getWith("bd", ""), List(User("bdmendes")))

    intercept[UnexpectedArguments]:
      val _ = repository.getWith("bd", "mendes")

    assertEquals(repository.calls(it.getWith).map(_.startsWith), List("bd", "bd"))

  test("inspect calls on methods with contextual parameters"):
    val repository =
      mock[Repository[User]].on(it.greet(_: Boolean)(using _: User)): (_, user) =>
        s"Hello, ${user.username}!"

    assertEquals(repository.greet(false)(using User("bdmendes")), "Hello, bdmendes!")

    assertEquals(
      repository.calls(it.greet(_: Boolean)(using _: User)),
      List(false -> User("bdmendes"))
    )

  test("inspect calls on methods with context bounds"):
    trait Encoder[A]:
      def encode(value: A): String

    trait Service:
      def encode[A: Encoder](value: A): String

    given Encoder[Int]:
      def encode(value: Int): String = value.toString

    val service =
      mock[Service].on(it.encode[Int](_: Int)(using _: Encoder[Int])): (value, encoder) =>
        encoder.encode(value)

    assertEquals(service.encode(42), "42")
    assertEquals(
      service.calls(it.encode[Int](_: Int)(using _: Encoder[Int])).map(_.value),
      List(42)
    )

  test("inspect calls on methods with by-name parameters"):
    val repository = mock[Repository[User]].on(it.hasCount(_: Int))(_ => true)

    assert(repository.hasCount(0))
    assert(repository.hasCount(2))

    assertEquals(repository.calls(it.hasCount(_: Int)), List(0, 2))

  test("inspect calls on methods with by-name parameters containing nullary functions"):
    trait Foo:
      def bar(f: => () => Int): Int

    val foo = mock[Foo].on(it.bar(_: (() => Int)))(f => f())

    assertEquals(foo.bar(() => 1), 1)
    assertEquals(foo.calls(it.bar(_: (() => Int))).map(_.apply()), List(1))

  test("inspect calls on methods with by-name array parameters"):
    class Store:
      def save(key: String, entries: => Array[String]): String = s"$key:${entries.length}"

    val store = spy(new Store)

    assertEquals(store.save("key", Array("entry", "other")), "key:2")

    assertEquals(
      store
        .calls(it.save(_: String, _: Array[String]))
        .map((key, entries) => (key, entries.toList)),
      List(("key", List("entry", "other")))
    )

  test("inspect calls on methods with by-name parameters, caching the arguments"):
    var counter = 0

    def touch =
      counter += 1
      counter

    trait Getter:
      def tell(c: => Int): Int

    val getter = mock[Getter].on(it.tell(_: Int))(c => c)

    getter.tell(touch)

    assertEquals(getter.calls(it.tell(_: Int)), List(1))
    assertEquals(getter.calls(it.tell(_: Int)), List(1))

  test("cache a spy's by-name argument on first inspection"):
    class Reader:
      def read(value: => Int): Int = value

    val reader = spy(new Reader)
    var counter = 0
    def next(): Int =
      counter += 1
      counter

    // Our API forces the evaluation of by-name parameters, so there's really no way
    // to avoid the first `calls` effect without modifying the original method semantics.
    // Even so, check that our implementation caches the first inspection value.
    assertEquals(reader.read(next()), 1)
    assertEquals(reader.calls(it.read(_: Int)), List(2))
    assertEquals(reader.calls(it.read(_: Int)), List(2))
    assertEquals(counter, 2)
    assertEquals(reader.read(next()), 3)
    assertEquals(reader.calls(it.read(_: Int)), List(2, 4))
    assertEquals(reader.calls(it.read(_: Int)), List(2, 4))
    assertEquals(counter, 4)

  test("inspect calls on methods with variable arguments"):
    val repository =
      mock[Repository[User]].on(it.containsOneOf(_*)): names =>
        names.contains("bdmendes")

    val _ = repository.containsOneOf("bdmendes", "apmendes")

    assertEquals(repository.calls(it.containsOneOf(_*)), List(Seq("bdmendes", "apmendes")))

  test("inspect calls on overloaded methods"):
    val repository = mock[Repository[User]].on(it.contains(_: String))(_ => true)

    val _ = repository.contains("bdmendes")

    intercept[UnstubbedMethod]:
      val _ = repository.contains(mockUsers.head)

    assertEquals(repository.calls(it.contains(_: String)), List("bdmendes"))

  test("inspect calls on methods with default arguments"):
    val repository =
      mock[Repository[User]]
        .on(it.getWithDefaults)(_ => List.empty)
        .on(it.getWithDefaultsFree)(_ => List.empty)

    val _ = repository.getWithDefaults("bdmendes")
    val _ = repository.getWithDefaultsFree("bdmendes")

    // This default touched a class value, so we swallow the NPE.
    locally:
      import scala.language.unsafeNulls
      assertEquals(repository.calls(it.getWithDefaults), List(("bdmendes", null)))

    // This default is okay.
    assertEquals(repository.calls(it.getWithDefaultsFree), List(("bdmendes", None)))

  test("count calls on values"):
    val repository = mock[Repository[String]].on(it.longName)(_ => "database")

    assertEquals(repository.longName, "database")

    assertEquals(repository.times(it.longName), 1)

    assertEquals(repository.longName, "database")
    assertEquals(repository.longName, "database")

    assertEquals(repository.times(it.longName), 3)

  test("count calls on methods with 0 parameters"):
    val repository = mock[Repository[String]].on(() => it.get)(_ => List.empty)

    assertEquals(repository.get, List.empty)

    assertEquals(repository.times(() => it.get), 1)

    assertEquals(repository.get, List.empty)
    assertEquals(repository.get, List.empty)

    assertEquals(repository.times(() => it.get), 3)

  test("count calls on methods with 0 parameters, minding erasure"):
    val repository =
      mock[Repository[String]]
        .on(() => it.get)(_ => List.empty)
        .on(() => it.getNames)(_ => List.empty)

    assertEquals(repository.times(() => it.get), 0)
    assertEquals(repository.times(() => it.getNames), 0)

    assertEquals(repository.get, List.empty)
    assertEquals(repository.getNames, List.empty)
    assertEquals(repository.getNames, List.empty)

    assertEquals(repository.times(() => it.get), 1)
    assertEquals(repository.times(() => it.getNames), 2)

  test("count calls on methods with 0 parameters, minding primitive erasure"):
    trait Box[T]:
      def get: T

    val box = mock[Box[Int]].on(it.get)(_ => 1)

    assertEquals(box.times(it.get), 0)

    assertEquals(box.get, 1)
    assertEquals(box.get, 1)

    assertEquals(box.times(it.get), 2)

  test("count calls on methods with 1 parameter"):
    val repository = mock[Repository[String]].on(it.exists)(_ == "bdmendes")

    assertEquals(repository.calls(it.exists), List.empty)

    assert(repository.exists("bdmendes"))
    assert(!repository.exists("apmendes"))

    assertEquals(repository.times(it.exists), 2)

  test("count calls on methods with 2 parameters"):
    val repository =
      mock[Repository[User]].on(it.getWith): (start, end) =>
        mockUsers.filter(u => u.username.startsWith(start) && u.username.endsWith(end))

    assertEquals(repository.getWith("bd", "mendes"), List(User("bdmendes")))
    assertEquals(repository.getWith("bd", ""), List(User("bdmendes")))

    assertEquals(repository.times(it.getWith), 2)

  test("count calls on methods with contextual parameters"):
    val repository =
      mock[Repository[User]].on(it.greet(_: Boolean)(using _: User)): (_, user) =>
        s"Hello, ${user.username}!"

    assertEquals(repository.greet(false)(using User("bdmendes")), "Hello, bdmendes!")

    assertEquals(repository.times(it.greet(_: Boolean)(using _: User)), 1)

  test("count calls on methods with by-name parameters"):
    val repository = mock[Repository[User]].on(it.hasCount(_: Int))(_ => true)

    assert(repository.hasCount(0))
    assert(repository.hasCount(2))

    assertEquals(repository.times(it.hasCount(_: Int)), 2)

  test("count calls on methods with by-name array parameters"):
    class Store:
      def count(entries: => Array[String]): Int = entries.length
      def save(key: String, entries: => Array[String]): String = s"$key:${entries.length}"

    val store = spy(new Store)
    val _ = store.count(Array("entry"))
    val _ = store.save("key", Array("entry", "other"))

    assertEquals(store.times(it.count(_: Array[String])), 1)
    assertEquals(store.times(it.save(_: String, _: Array[String])), 1)

  test("count calls on methods with variable arguments"):
    val repository =
      mock[Repository[User]].on(it.containsOneOf(_*)): names =>
        names.contains("bdmendes")

    val _ = repository.containsOneOf("bdmendes", "apmendes")

    assertEquals(repository.times(it.containsOneOf(_*)), 1)

  test("count calls on overloaded methods"):
    val repository = mock[Repository[User]].on(it.contains(_: String))(_ => true)

    val _ = repository.contains("bdmendes")

    intercept[UnstubbedMethod]:
      val _ = repository.contains(mockUsers.head)

    assertEquals(repository.times(it.contains(_: String)), 1)

  test("count calls on overloaded methods with different arities"):
    val repository =
      mock[Repository[User]]
        .on(() => it.get)(_ => List.empty)
        .on(it.get(_: Boolean))(_ => List.empty)

    val _ = repository.get
    val _ = repository.get(true)

    assertEquals(repository.times(() => it.get), 1)
    assertEquals(repository.times(it.get(_: Boolean)), 1)

  test("reject received unrelated expression"):
    def assertHasRejection(errors: String) =
      assert(errors.contains("Expected direct selection of a mockable method"), errors)

    // The compiler can't see that this is evaluated below, so silence the warning by forcing it.
    val repository = mock[Repository[User]]
    val _ = repository

    assertHasRejection(compileErrors("""repository.on(it.calls)(_ => List.empty)"""))
    assertHasRejection(compileErrors("""repository.on((_: String) => true)(_ => true)"""))
    assertHasRejection(compileErrors("""repository.times((_: String) => true)"""))
    assertHasRejection(compileErrors("""repository.calls((_: String) => true)"""))
    assertHasRejection(compileErrors("""repository.real((_: String) => true)"""))
    assertHasRejection(compileErrors("""repository.onCall((_: String) => true)(_ => _ => true)"""))
    assertHasRejection(compileErrors("""repository.calledBefore(it.exists, (_: String) => true)"""))
    assertHasRejection(compileErrors("""repository.calledAfter(it.exists, (_: String) => true)"""))

    locally:
      import scala.language.unsafeNulls
      assertHasRejection(compileErrors("""repository.forward((_: String) => true, null)"""))

  test("reject unknown received method"):
    given User = mockUsers.head
    val _ = summon[User]

    class Admin extends User("boss")
    val _ = new Admin

    def assertHasRejection(errors: String, error: String) = assert(errors.contains(error))

    assertHasRejection(
      compileErrors("""mock[Repository[User]].on(it.greet)(_ => "hi!")"""),
      "Method greet in Repository[User] expects (Boolean, User) but received function expects (Boolean)"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].on(it.getNames)(_ => "bdmendes")"""),
      "Method getNames in Repository[User] expects () but received function expects (Int)"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].on((_: Int, _: Boolean) => it.get(true))"""),
      "Method get in Repository[User] expects (Boolean) but received function expects (Int, Boolean)"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].on((_: Int) => it.get(true))"""),
      "Method get in Repository[User] expects (Boolean) but received function expects (Int)"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].on(it.contains(_: Admin))"""),
      "Method contains in Repository[User] expects (User) but received function expects (Admin)"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].on(() => println(it.get))(_ => ())"""),
      "Method get in Repository[User] returns List[User] but received function returns Unit"
    )

  test("reject methods Mockito does not intercept"):
    def assertHasRejection(errors: String, method: String) =
      assert(errors.contains(s"Method $method in Repository[User] is not mockable"), errors)

    assertHasRejection(
      compileErrors("""mock[Repository[User]].on(() => it.hashCode())(_ => 1)"""),
      "hashCode"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].on((x: Any) => it.equals(x))(_ => true)"""),
      "equals"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].on(() => it.getClass())"""),
      "getClass"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].on(() => it.synchronized(42))"""),
      "synchronized"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].on((millis: Long) => it.wait(millis))"""),
      "wait"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].onCall(() => it.hashCode())(_ => _ => 1)"""),
      "hashCode"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].real(() => it.hashCode())"""),
      "hashCode"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].times(() => it.hashCode())"""),
      "hashCode"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].times((x: Any) => it.equals(x))"""),
      "equals"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].calls((x: Any) => it.equals(x))"""),
      "equals"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].calledBefore(() => it.hashCode(), it.exists)"""),
      "hashCode"
    )
    assertHasRejection(
      compileErrors("""mock[Repository[User]].calledAfter((x: Any) => it.equals(x), it.exists)"""),
      "equals"
    )

    locally:
      import scala.language.unsafeNulls
      assertHasRejection(
        compileErrors("""mock[Repository[User]].forward(() => it.hashCode(), null)"""),
        "hashCode"
      )

    // Overloads are regular methods.
    trait Foo:
      def equals(other: Foo): Boolean

    val foo = mock[Foo]
    val _ = foo.on(foo.equals(_: Foo))(_ => true)

    assert(foo.equals(foo))
    assertEquals(foo.times(foo.equals(_: Foo)), 1)

  test("support nullable array arguments"):
    trait Store:
      def save(key: String, entries: Array[String] | Null): Boolean
      def flush(): Unit

    val store = mock[Store].on(it.save)(_ => true).on(() => it.flush())(_ => ())

    assert(store.save("empty", null))
    store.flush()

    assertEquals(store.calls(it.save), List(("empty", null)))
    assertEquals(store.times(it.save), 1)
    assert(store.calledBefore(it.save, () => it.flush()))

  test("support Java varargs methods"):
    val stream =
      mock[java.io.PrintStream].on((f: String, as: Array[AnyRef]) => it.printf(f, as*))(_ => it)

    val _ = stream.printf("none")
    val _ = stream.printf("%s", "a")
    val _ = stream.printf("%s %s", "a", "b")

    assertEquals(stream.times((f: String, as: Array[AnyRef]) => it.printf(f, as*)), 3)
    assertEquals(
      stream
        .calls((f: String, as: Array[AnyRef]) => it.printf(f, as*))
        .map((f, as) => (f, as.toSeq)),
      List(("none", Seq()), ("%s", Seq("a")), ("%s %s", Seq("a", "b")))
    )

  test("dispatch a method with 0 parameters to a real instance"):
    val mockRepository = mock[Repository[User]].forward(() => it.get, realRepository)

    assertEquals(mockRepository.get, mockUsers)
    assertEquals(mockRepository.get, mockUsers)

    assertEquals(realRepository.get, mockUsers)

    // Invocations of the real instance are not intercepted.
    assertEquals(mockRepository.times(() => it.get), 2)

    // This method was not forwarded, so expect a real method call failure.
    intercept[UnstubbedMethod]:
      val _ = mockRepository.exists("bdmendes")

    // Methods referenced as values reach the real instance on every call.
    val pool = mock[Repository.type].forward(it.randomName, Repository)
    assertNotEquals(pool.randomName, pool.randomName)

  test("dispatch a method with 1 parameter to a real instance"):
    val mockRepository = mock[Repository[User]].forward(it.exists, realRepository)

    assert(mockRepository.exists("bdmendes"))
    assert(!mockRepository.exists("luismontenegro"))

    assertEquals(mockRepository.calls(it.exists), List("bdmendes", "luismontenegro"))

    assert(realRepository.exists("bdmendes"))
    assert(!realRepository.exists("luismontenegro"))

    // Invocations of the real instance are not intercepted.
    assertEquals(mockRepository.times(it.exists), 2)

    // This method was not forwarded, so expect a real method call failure.
    intercept[UnstubbedMethod]:
      val _ = mockRepository.get

  test("dispatch a method with 2 parameters to a real instance"):
    val mockRepository = mock[Repository[User]].forward(it.getWith, realRepository)

    assertEquals(mockRepository.getWith("bd", "mendes"), List(User("bdmendes")))
    assertEquals(mockRepository.getWith("missing", "mendes"), List.empty)

    assertEquals(mockRepository.calls(it.getWith), List(("bd", "mendes"), ("missing", "mendes")))

    assertEquals(realRepository.getWith("bd", "mendes"), List(User("bdmendes")))
    assertEquals(realRepository.getWith("missing", "mendes"), List.empty)

    // Invocations of the real instance are not intercepted.
    assertEquals(mockRepository.times(it.getWith), 2)

    // This method was not forwarded, so expect a real method call failure.
    intercept[UnstubbedMethod]:
      val _ = mockRepository.get

  test("integrate with an effect system"):
    given ExecutionContext = ExecutionContext.global

    // Let's simulate cats-effect `IO`.
    class IO[+V](val execute: () => Future[V]):
      def flatMap[T](f: V => IO[T]): IO[T] =
        new IO(() => execute().flatMap(res => f(res).execute()))
      def map[T](f: V => T): IO[T] = new IO(() => execute().map(f))
      def unsafeRunSync() = Await.result(execute(), 1.second)

    object IO:
      def apply[V](v: => V) = pure(v)
      def pure[V](v: => V) = new IO(() => Future(v))
      def raiseError[V](e: => Throwable) = new IO[V](() => Future.failed(e))

    // An "effectful" class.
    abstract class EffectRepository[T]:
      def exists(username: String): IO[Boolean]

    val repository =
      mock[EffectRepository[User]].on(it.exists):
        case "bdmendes" =>
          IO(true)
        case _ =>
          IO.raiseError(IllegalArgumentException("Unexpected user"))

    intercept[IllegalArgumentException]:
      val errored =
        for
          _ <- repository.exists("apmendes")
          bd <- repository.exists("bdmendes")
        yield bd
      val _ = errored.unsafeRunSync()

    assert(repository.exists("bdmendes").unsafeRunSync())

  test("define stubs outside of declaring scope"):
    trait MockData:
      lazy val repository = mock[Repository[User]]

    new MockData:
      repository.on(it.getWith)(_ => List.empty)
      assertEquals(repository.getWith("bd", "mendes"), List.empty)
      assertEquals(repository.times(it.getWith), 1)
      assertEquals(repository.calls(it.getWith), List(("bd", "mendes")))

  test("call a real method that dispatches to a stub"):
    abstract class Getter:
      def blank: Boolean
      def getNames: List[String]
      def getNamesAdapter = getNames
      def getNamesAdapterWithParam(
          @unused
          dummy: String
      ) = getNames

    val names = mockUsers.map(_.username)
    val getter =
      mock[Getter]
        .on(() => it.getNames)(_ => names)
        .real(() => it.getNamesAdapter)
        .real(it.getNamesAdapterWithParam)

    assertEquals(getter.getNamesAdapter, names)
    assertEquals(getter.getNamesAdapterWithParam("dummy"), names)

    assertEquals(getter.times(() => it.getNames), 2)

    intercept[MockitoException]:
      val _ = getter.real(it.blank)

  test("not call the real method as a side effect of stubbing"):
    var tracker = 0

    class Getter:
      def find(name: String): Boolean =
        tracker += 1
        true
      def get: List[String] =
        tracker += 1
        List.empty
      def unstubbed(
          @unused
          dummy: String
      ): Integer =
        tracker += 1
        0

    val getter = mock[Getter]

    val _ = getter.on(it.find)(_ => false)
    assertEquals(tracker, 0)

    val _ = getter.on(() => it.get)(_ => List.empty)
    assertEquals(tracker, 0)

    assertEquals(getter.times(it.unstubbed), 0)
    assertEquals(getter.calls(it.unstubbed), List.empty)
    assertEquals(tracker, 0)

    val _ = getter.real(it.unstubbed)
    assertEquals(tracker, 0)

    locally:
      import scala.language.unsafeNulls
      val _ = getter.forward(it.unstubbed, null)
      assertEquals(tracker, 0)

    val _ = getter.onCall(it.unstubbed)
    assertEquals(tracker, 0)

  test("not call a thunk as a side effect of stubbing"):
    var counter = 0

    trait Getter:
      def go(f: () => Future[Unit]): Unit

    val getter = mock[Getter].on(it.go)(_ => ())

    val _ = getter.go(() => Future.successful(counter += 1))

    assertEquals(getter.times(it.go), 1)
    assertEquals(counter, 0)

  test("accept a stub compiling to primitive types"):
    trait Monitor:
      def register[F[_], V](data: F[V]): F[V]

    type Id[A] = A

    val monitor = mock[Monitor].on(it.register(_: Id[Int]))(identity(_))
    assertEquals(monitor.register[Id, Int](1), 1)
    assertEquals(monitor.calls(it.register(_: Id[Int])), List(1))

  test("always use the last set up stub"):
    var tracker = 0
    val repository =
      mock[Repository[User]]
        .on(() => it.get): _ =>
          tracker += 1
          mockUsers
        .on(() => it.get): _ =>
          tracker += 1
          List.empty

    assertEquals(repository.get, List.empty)
    assertEquals(tracker, 1)
    assertEquals(repository.times(() => it.get), 1)

  test("change behavior based on call number"):
    val repository =
      mock[Repository[User]]
        .onCall(() => it.get):
          case 1 =>
            _ => List(mockUsers.head)
          case _ =>
            _ => List.empty
        .onCall(it.exists):
          case 1 | 2 =>
            _ == "bdmendes"
          case _ =>
            case s if s.nonEmpty =>
              false

    assert(typeChecks("repository.onCall(() => it.get)(_ => _ => List.empty)"))
    assert(!typeChecks("repository.onCall(() => it.get)(_ => _ => 1)"))

    assertEquals(repository.get, List(mockUsers.head))
    assertEquals(repository.get, List.empty)
    assertEquals(repository.get, List.empty)
    assertEquals(repository.times(() => it.get), 3)

    assertEquals(repository.exists("bdmendes"), true)
    assertEquals(repository.exists("johndoe"), false)
    assertEquals(repository.exists("bdmendes"), false)
    assertEquals(repository.times(it.exists), 3)

    intercept[UnexpectedArguments]:
      repository.exists("")

  test("throw on unexpected call number"):
    val repository =
      mock[Repository[User]].onCall(it.exists):
        case 1 =>
          _ == "bdmendes"

    assertEquals(repository.exists("bdmendes"), true)

    intercept[UnexpectedCallNumber]:
      repository.exists("bdmendes")

  test("reset call number count if stub is reconfigured"):
    trait Counter:
      def tap: Int

    val counter = mock[Counter].onCall(() => it.tap)(times => _ => times)

    assertEquals(counter.tap, 1)
    assertEquals(counter.tap, 2)

    counter.onCall(() => it.tap)(times => _ => times * 10)

    assertEquals(counter.tap, 10)
    assertEquals(counter.tap, 20)

    assertEquals(counter.times(() => it.tap), 4)

  test("throw on incompatible received argument type"):
    trait Monitor:
      def register[F[_], V](data: => F[V]): F[V]

    type Id[A] = A

    val monitor = mock[Monitor].on(it.register(_: Id[Int]))(identity(_))

    assertEquals(monitor.register[Id, Int](1), 1)

    intercept[UnexpectedType]:
      val _ = monitor.register[List, Int](List(1))

    intercept[UnexpectedType]:
      val _ = monitor.calls(it.register(_: List[Int]))

    // `times` does not touch captured values.
    assertEquals(monitor.times(it.register(_: List[Int])), 2)

  test("recover from a failure while stubbing"):
    intercept[NullPointerException]:
      // An invalid eta-expansion not caught by the macro sanity check.
      mock[Repository[User]].on((s: String) => it.exists(s.trim))(_ => true)

    val repository = mock[Repository[User]].on(it.exists)(_ => true)

    assert(repository.exists("bdmendes"))

  test("recover from a failure while verifying"):
    val repository = mock[Repository[User]].on(it.exists)(_ => true)

    intercept[NullPointerException]:
      // An invalid eta-expansion not caught by the macro sanity check.
      repository.times((s: String) => it.exists(s.trim))

    assertEquals(repository.times(it.exists), 0)

  test("reason about invocation orders"):
    val repository =
      mock[Repository[User]].on(it.exists)(_ => true).on(() => it.getNames)(_ => List.empty)

    // No methods called yet.
    assert(!repository.calledBefore(it.exists, () => it.getNames))
    assert(!repository.calledBefore(() => it.getNames, it.exists))

    val _ = repository.exists("bdmendes")

    // Only the first method was called.
    assert(!repository.calledBefore(it.exists, () => it.getNames))
    assert(!repository.calledBefore(() => it.getNames, it.exists))

    val _ = repository.getNames

    // Both methods were called; `exists` was called before `getNames`.
    assert(repository.calledBefore(it.exists, () => it.getNames))
    assert(!repository.calledBefore(() => it.getNames, it.exists))

    val _ = repository.getNames

    // `getNames` being called again does not change the query result.
    assert(repository.calledBefore(it.exists, () => it.getNames))
    assert(!repository.calledBefore(() => it.getNames, it.exists))

    val _ = repository.exists("bdmendes")

    // Now, `exists` does appear after a `getNames`.
    assert(!repository.calledBefore(it.exists, () => it.getNames))
    assert(repository.calledBefore(() => it.getNames, it.exists))

  test("reason about invocation orders reversed"):
    val repository =
      mock[Repository[User]].on(it.exists)(_ => true).on(() => it.getNames)(_ => List.empty)

    assert(!repository.calledAfter(it.exists, () => it.getNames))
    assert(!repository.calledAfter(() => it.getNames, it.exists))

    val _ = repository.exists("bdmendes")
    val _ = repository.getNames

    assert(!repository.calledAfter(it.exists, () => it.getNames))
    assert(repository.calledAfter(() => it.getNames, it.exists))

  test("mock an object type"):
    val repository =
      mock[Repository.type].on(it.suffix)(_ => "RepoMock").on(it.randomName)(_ => "fixed-uuid")

    val service = Service(realRepository, repository)

    assertEquals(repository.suffix, "RepoMock")
    assertEquals(service.randomName, "fixed-uuid")
    assertEquals(service.randomName, "fixed-uuid")

    assertEquals(repository.times(it.suffix), 1)
    assertEquals(repository.times(it.randomName), 2)

  test("spy on a lambda with 1 parameter"):
    val f = spy((n: Int) => n * 2)

    assertEquals(f(2), 4)
    assertEquals(f.times(it.apply), 1)
    assertEquals(f.calls(it.apply), List(2))

  test("spy on a lambda with 2 parameters"):
    val f = spy((_: String, _: String) => "dummy")

    assertEquals(f("a", "b"), "dummy")
    assertEquals(f.times(it.apply), 1)
    assertEquals(f.calls(it.apply), List(("a", "b")))

  test("spy on a lambda, even if used via transformer"):
    val f = spy((_: String, _: String) => "dummy")

    assertEquals(f.tupled("a", "b"), "dummy")
    assertEquals(f.times(it.apply), 1)
    assertEquals(f.calls(it.apply), List(("a", "b")))

  test("return self on a stub"):
    trait Counter:
      def increment(): Counter
      def value: Int

    val counter =
      mock[Counter]
        .on(() => it.increment())(_ => it)
        .on(it.value)(_ => it.times(() => it.increment()))

    assertEquals(counter.increment().increment(), counter)
    assertEquals(counter.times(() => it.increment()), 2)
    assertEquals(counter.value, 2)

  test("return self on an onCall stub"):
    trait Counter:
      def increment(): Counter
      def value: Int

    val counter =
      mock[Counter]
        .onCall(() => it.increment())(_ => _ => it)
        .onCall(it.value)(_ => _ => it.times(() => it.increment()))

    assertEquals(counter.increment().increment(), counter)
    assertEquals(counter.times(() => it.increment()), 2)
    assertEquals(counter.value, 2)

  test("be resilient to different target names"):
    trait Foo:
      @targetName("someNullary")
      def nullary: String

    val foo = mock[Foo].on(() => it.nullary)(_ => "bar")
    assertEquals(foo.nullary, "bar")
    assertEquals(foo.times(() => it.nullary), 1)

  test("allow partial mocking in spies"):
    val repository = spy(realRepository)

    assertEquals(repository.get, mockUsers)
    assertEquals(repository.exists("bdmendes"), true)

    repository.on(() => it.get)(_ => List.empty)

    assertEquals(repository.get, List.empty)
    assertEquals(repository.exists("bdmendes"), true)

    assertEquals(repository.times(() => it.get), 2)
    assertEquals(repository.times(it.exists), 2)
    assertEquals(repository.calls(it.exists), List("bdmendes", "bdmendes"))

  test("preserve the real instance semantics in a spy"):
    class Getter:
      def get: Int = 0

    val getter = Getter()
    val getterSpy = spy(getter).on(it.get)(_ => getter.get + 1)

    assertEquals(getterSpy.get, 1)
    assertEquals(getterSpy.times(it.get), 1)

    assertEquals(getter.get, 0)
    assertEquals(getterSpy.times(it.get), 1)

  test("accept a stub on methods defined in super classes"):
    class Foo
    val m = mock[Foo].on(() => it.toString)(_ => "mocked")
    assertEquals(m.toString, "mocked")

  test("accept a stub on final methods"):
    class Foo:
      final def bar = 0
    val m = mock[Foo].on(() => it.bar)(_ => 1)
    assertEquals(m.bar, 1)

  test("not call a thunk as a side effect of stubbing against a super type"):
    trait Foo:
      def bar(a: Any): Int

    var counter = 0
    val foo = mock[Foo].on(it.bar)(f => 0)
    assertEquals(foo.bar(() => counter += 1), 0)
    assertEquals(counter, 0)

  test("disallow mocking non reference types"):
    object Outer:
      opaque type SpookyUser = User
      extension (u: SpookyUser)
        def pretty = "yes"
        def toUser: User = u

    def assertNotAnyRef(errors: String) =
      assert(errors.contains("does not conform to upper bound AnyRef"), errors)

    def assertNotSingleType(errors: String, tpe: String) =
      assert(
        errors.contains(s"Mocking union or intersection types such as $tpe is not supported"),
        errors
      )

    assertNotAnyRef(compileErrors("""mock[Outer.SpookyUser]"""))
    assertNotAnyRef(compileErrors("""mock[String | Outer.SpookyUser]"""))
    assertNotAnyRef(compileErrors("""mock[Long]"""))
    assertNotAnyRef(compileErrors("""mock[Int]"""))

    assertNotSingleType(
      compileErrors("""mock[User & Repository[User]]"""),
      "User & Repository[User]"
    )
    assertNotSingleType(
      compileErrors("""mock[User | Repository[User]]"""),
      "User | Repository[User]"
    )
    assertNotSingleType(
      compileErrors("""spy[User | Repository[User]](User("bdmendes"))"""),
      "User | Repository[User]"
    )

    // Of course, with inside knowledge, we can tricky the compiler into mocking opaque types.
    // This should be used as a last resort; depend on an interface instead.
    val spooky = mock[User].on(it.username)(_ => "tampered").asInstanceOf[Outer.SpookyUser]
    assertEquals(spooky.pretty, "yes")
    assertEquals(spooky.toUser.username, "tampered")

  test("support methods with value classes"):
    trait Registry[T]:
      def find(id: UserId): UserId
      def lookup(id: T): T

    val registry = mock[Registry[UserId]].on(it.find)(id => id).on(it.lookup)(id => id)

    assertEquals(registry.find(UserId("hello")), UserId("hello"))
    assertEquals(registry.lookup(UserId("hi")), UserId("hi"))
    assertEquals(registry.calls(it.find), List(UserId("hello")))
    assertEquals(registry.calls(it.lookup), List(UserId("hi")))

  test("support methods with value classes with private members"):
    trait Vault:
      def rotate(token: Token): Token

    val vault = mock[Vault].on(it.rotate)(token => Token.of(s"${token.show}!"))

    assertEquals(vault.rotate(Token.of("secret")).show, "secret!")
    assertEquals(vault.calls(it.rotate).map(_.show), List("secret"))

  test("support methods with value classes on mocks widened to a generic type"):
    trait Registry[T]:
      def find(id: T): T

    class UserRegistry extends Registry[UserId]:
      override def find(id: UserId): UserId = id

    val registry: Mock[Registry[UserId]] = mock[UserRegistry]
    val _ = registry.on(it.find)(id => UserId(s"${id.id}!"))

    assertEquals(registry.find(UserId("hello")), UserId("hello!"))
    assertEquals(registry.calls(it.find), List(UserId("hello")))

  test("support methods with value classes erased to Object"):
    trait Inbox:
      def peek: Payload
      def push(payload: Payload, priority: Int): Unit

    val inbox = mock[Inbox].on(it.peek)(_ => Payload("hello")).on(it.push)(_ => ())
    inbox.push(Payload(Payload("hi")), 1)

    assertEquals(inbox.peek.value, "hello")
    assertEquals(inbox.calls(it.push).map(_.payload), List(Payload(Payload("hi"))))

object SmockitoSpec:

  abstract class Repository[T](val name: String):
    val longName = s"${name}${Repository.suffix}"
    def track(): Unit
    def tag[V](x: List[V]): (List[V], List[String])
    def get: List[T]
    def get(odd: Boolean): List[T]
    def getNames: List[String]
    def exists(username: String): Boolean
    def hasCount(count: => Int): Boolean
    def contains(user: User): Boolean
    def contains(username: String): Boolean
    def containsOneOf(username: String*): Boolean
    def getWith(startsWith: String, endsWith: String): List[T]
    def getWithDefaults(startsWith: String, endsWith: Option[String] = Some(name.toString)): List[T]
    def getWithDefaultsFree(startsWith: String, endsWith: Option[String] = None): List[T]
    def getWithCurried(startsWith: String)(endsWith: String): List[T]
    def greet(upper: Boolean)(using T): String

  object Repository:
    val suffix = "Repository"
    def randomName: String = java.util.UUID.randomUUID().toString

  abstract class FancyRepository[T] extends Repository[T]("fancy")

  class Service[T](repository: Repository[T], pool: Repository.type = Repository):
    def getWith(f: T => Boolean): List[T] = repository.get.filter(f)
    def exists(username: String): Boolean = repository.exists(username)
    def randomName = pool.randomName

  case class User(username: String)

  case class UserId(id: String) extends AnyVal

  case class Payload(value: Any) extends AnyVal

  class Token private (private val value: String) extends AnyVal:
    def show: String = value

  object Token:
    def of(value: String): Token = Token(value)

  private val mockUsers =
    List(User("bdmendes"), User("apmendes"), User("sirze01"), User("fernandorego"))

  private val realRepository: FancyRepository[User] =
    new FancyRepository[User]:
      override def track(): Unit = ()
      override def tag[V](x: List[V]): (List[V], List[String]) =
        (x, x.map(y => s"${longName}_${y}"))
      override def get: List[User] = mockUsers
      override def get(odd: Boolean): List[User] = mockUsers
      override def getNames: List[String] = mockUsers.map(_.username)
      override def exists(username: String): Boolean = getNames.contains(username)
      override def hasCount(count: => Int): Boolean = getNames.size == count
      override def contains(user: User): Boolean = mockUsers.contains(user)
      override def contains(username: String): Boolean = exists(username)
      override def containsOneOf(username: String*): Boolean = username.exists(contains)
      override def getWith(startsWith: String, endsWith: String): List[User] =
        mockUsers.filter: user =>
          user.username.startsWith(startsWith) && user.username.endsWith(endsWith)
      override def getWithDefaults(
          startsWith: String,
          endsWith: Option[String] = Some("dummy")
      ): List[User] = getWith(startsWith, endsWith.getOrElse(""))
      override def getWithDefaultsFree(
          startsWith: String,
          endsWith: Option[String] = None
      ): List[User] = getWith(startsWith, endsWith.getOrElse(""))
      override def getWithCurried(startsWith: String)(endsWith: String): List[User] =
        getWith(startsWith, endsWith)
      override def greet(upper: Boolean)(using user: User): String =
        val s = s"Hello, ${user.username}!"
        if upper then
          s.toUpperCase
        else
          s
