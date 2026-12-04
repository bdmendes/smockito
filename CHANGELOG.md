# Changelog

<!--
Use the following schema when setting up the Changelog for a new release.

## Major-Minor-Patch - YYYY-MM-DD

Description.

### What's Changed

* A commit by @johndoe in https://github.com/bdmendes/smockito/pull/x

**Full Changelog**: https://github.com/bdmendes/smockito/compare/<prev>...<this>
-->

## 3.2.1 - 2026-12-04

Smockito's agent now uses only JDK types, so it can start in scenarios where the Scala library is not yet available.

### What's Changed
* Remove Scala library dependency of MockitoAgent by @bdmendes in https://github.com/bdmendes/smockito/pull/347

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v3.2.0...v3.2.1

## 3.2.0 - 2026-11-27

This release reduces the memory usage of `calls`, updates the Mockito engine to 5.25.0 and includes some bug fixes.

### What's Changed
* Disallow overriding spy type parameter to union or intersection types by @bdmendes in https://github.com/bdmendes/smockito/pull/336
* Support null arrays; unify times and fix by-name array parameters by @bdmendes in https://github.com/bdmendes/smockito/pull/337
* Unify `calls` implementation with `times`; cache spy by-name inspections by @bdmendes in https://github.com/bdmendes/smockito/pull/343
* Update Mockito to 5.25 by @bdmendes in https://github.com/bdmendes/smockito/pull/344

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v3.1.0...v3.2.0

## 3.1.0 - 2026-11-21

This release includes improved support for Java variable arguments, Scala value classes and a bunch of bug fixes. It also updates the Mockito engine to 5.24.0.

### What's Changed
* Update mockito-core to 5.24.0 by @scala-steward in https://github.com/bdmendes/smockito/pull/313
* Add regression test for spy piggyback semantics by @bdmendes in https://github.com/bdmendes/smockito/pull/318
* Provide own custom VerificationMode for more resilient nullary times by @bdmendes in https://github.com/bdmendes/smockito/pull/322
* Reject mocking `equals` and `hashCode` at compile time by @bdmendes in https://github.com/bdmendes/smockito/pull/323
* Re-evaluate parameterless defs on forward by @bdmendes in https://github.com/bdmendes/smockito/pull/324
* Clear Mockito errors at exception throw time by @bdmendes in https://github.com/bdmendes/smockito/pull/325
* Answer toString by default by @bdmendes in https://github.com/bdmendes/smockito/pull/326
* Reject union and intersection types by @bdmendes in https://github.com/bdmendes/smockito/pull/327
* Cache by name arguments in stubs by @bdmendes in https://github.com/bdmendes/smockito/pull/330
* Preserve actual Function0 overrides by @bdmendes in https://github.com/bdmendes/smockito/pull/331
* Reject mocking all default methods of base types by @bdmendes in https://github.com/bdmendes/smockito/pull/332
* Support value classes argument and return values by @bdmendes in https://github.com/bdmendes/smockito/pull/333
* Support mocking Java methods with varargs by @bdmendes in https://github.com/bdmendes/smockito/pull/334
* Strenghten boxing and unboxing by @bdmendes in https://github.com/bdmendes/smockito/pull/335

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v3.0.0...v3.1.0

## 3.0.0 - 2026-09-22

Smockito 3 aims to make mocking even more straightforward.

While the base API is retained, method references can now be built from values, if they can unambiguously resolve to a method. This means that parameterless methods and values referenced as in `() => it.value` can now simply be referenced as `it.value`. The method accessor sanity check macro makes sure the conversion is safe.

The new release supports only Scala 3.9 LTS and later. Starting from now, arguments, as required by `on`/`onCall` and yielded by `calls`, for methods with multiple arguments, are named tuples, with the names extracted from the method signature. This breaks direct positional access such as `mock.calls(it.method).map(_._1)`; one can drop to a regular tuple via `toTuple`. The recommended new style is to refer to the parameter names: `mock.calls(it.method).map(_.paramName)`. Comparisons with regular tuples continue to work as per language semantics.

Internally, types have changed, so explicit type annotations may no longer compile. Existing idiomatic usages should mostly be unaffected.

Behind the scenes, the library has also prepared for the future, compiling with null safety and under `-source=future`. End users are unaffected by this decision.

### What's Changed
* Update Scala to 3.9 LTS by @bdmendes in https://github.com/bdmendes/smockito/pull/247
* Compile under `-Yexplicit-nulls` and `-Wsafe-init` by @bdmendes in https://github.com/bdmendes/smockito/pull/283
* Use named tuples in meta internally by @bdmendes in https://github.com/bdmendes/smockito/pull/294
* Lift non function values to mocked methods by @bdmendes in https://github.com/bdmendes/smockito/pull/299
* Lift `Stubber` and introduce named `Arguments` facility by @bdmendes in https://github.com/bdmendes/smockito/pull/301

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.8.1...v3.0.0

## 2.8.1 - 2026-08-22

This release makes Smockito reject mocking non-reference types at compile time, with the most notable examples being primitives and opaque types, that would not work as intended at runtime due to Mockito limitations. In addition, it includes a fix for certain scenarios where mocking a method with by-name parameters would throw a cast exception.

### What's Changed
* Require reference types; compile under `-source=future` by @bdmendes in https://github.com/bdmendes/smockito/pull/282
* Fix side effects of mismatched nullary function args by @bdmendes in https://github.com/bdmendes/smockito/pull/285
* Test and document disallowed primitive mocking by @bdmendes in https://github.com/bdmendes/smockito/pull/286

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.8.0...v2.8.1

## 2.8.0 - 2026-08-14

This release makes `onCall` accept a `PartialFunction` per invocation, throwing automatically on unwanted function arguments. This aligns it with `on`. Existing callers that did not resort to a function literal might have to adapt the code to the new signature.

### What's Changed
* Pin call number reset behavior and document it by @bdmendes in https://github.com/bdmendes/smockito/pull/278
* Invert onCall/on relationship for partiality by @bdmendes in https://github.com/bdmendes/smockito/pull/279

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.7.8...v2.8.0

## 2.7.8 - 2026-08-12

This release makes `it` correctly return `Mock[T]` instead of `T`, meaning you can now use mock methods on stubs, such as `calls` or `times`, without having to isolate the mock instance in a separate variable. Refer to the documentation and use with care. Happy mocking!

### What's Changed
* Return Mock[T] in `it` by @bdmendes in https://github.com/bdmendes/smockito/pull/275
* Add regression for extension match by @bdmendes in https://github.com/bdmendes/smockito/pull/276

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.7.7...v2.7.8

## 2.7.7 - 2026-07-18

This releases fixes an issue with recent Scala compiler backends that order bytecode instructions in a different way, triggering Mockito's `InvalidUseOfMatchersException`. This is particularly relevant for unblocking projects that are planning to upgrade to the upcoming Scala 3.9 LTS, which is just around the corner.

Behind the scenes, Smockito now uses sbt2 as its build tool and publishes its documentation website upon merge using a modern GitHub Actions flow. Users of sbt2 in downstream projects should be aware that the classpath under the new hermetic build semantics might require a specific configuration; see the README.

### What's Changed
* Publish site via GH Pages Action flow by @bdmendes in https://github.com/bdmendes/smockito/pull/248
* Add custom favicon by @bdmendes in https://github.com/bdmendes/smockito/pull/249
* Update sbt to 2.0 by @bdmendes in https://github.com/bdmendes/smockito/pull/234
* Add note about sbt 2 classpath hashing regression by @bdmendes in https://github.com/bdmendes/smockito/pull/251
* Calculate target beforehand by @bdmendes in https://github.com/bdmendes/smockito/pull/261

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.7.6...v2.7.7

## 2.7.6 - 2026-06-18

This release cleans up leftover code and lifts lambdas into concrete classes behind the scenes to make them available for spying in more scenarios.

### What's Changed
* Improve test coverage and remove needless macro dealiasing by @bdmendes in https://github.com/bdmendes/smockito/pull/238
* Remove unused ct util by @bdmendes in https://github.com/bdmendes/smockito/pull/239
* Lift lambdas into concrete classes available for spying by @bdmendes in https://github.com/bdmendes/smockito/pull/240

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.7.5...v2.7.6

## 2.7.5 - 2026-06-17

This release fixes an edge case where spying on lambas with multiple parameters would throw at runtime.

### What's Changed
* Convert directly without tupled call by @bdmendes in https://github.com/bdmendes/smockito/pull/236

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.7.4...v2.7.5

## 2.7.4 - 2026-06-14

This release fixes an issue where methods defined in super classes were deemed as invalid for mocking by the type sanity check macro at compile time.

### What's Changed
* Augment docs with Mockito considerations by @bdmendes in https://github.com/bdmendes/smockito/pull/227
* Update scala3-library to 3.3.8 by @scala-steward in https://github.com/bdmendes/smockito/pull/230
* Verify selector type via instance argument type by @bdmendes in https://github.com/bdmendes/smockito/pull/231

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.7.3...v2.7.4

## 2.7.3 - 2026-05-06

This is a bug fixing release. Opportunistically, given compile time checks have been hardened in recent versions, a whole class of bugs is impossible to happen at runtime, hence exception messages were simplified.

### What's Changed
* Fix times with targetNames by @bdmendes in https://github.com/bdmendes/smockito/pull/216
* Test for strict type equality in validation macro by @bdmendes in https://github.com/bdmendes/smockito/pull/219
* Simplify exception messages by @bdmendes in https://github.com/bdmendes/smockito/pull/220

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.7.2...v2.7.3

## 2.7.2 - 2026-05-03

This release tightens compile time checks for received methods even further, now ensuring that the received argument types match those of the referenced method, besides the parameter count.

### What's Changed
* Check for full parameter match in validation macro by @bdmendes in https://github.com/bdmendes/smockito/pull/213

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.7.1...v2.7.2

## 2.7.1 - 2026-05-02

This release further tightens compile time checks for received methods by verifying that their return type matches that of the referenced method. This should not break any current, valid usages.

### What's Changed
* Match return type of stub at compile time by @bdmendes in https://github.com/bdmendes/smockito/pull/211

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.7.0...v2.7.1

## 2.7.0 - 2026-05-02

This release introduces a new compile time check for the sanity of received method references via AST inspection: they must be direct selectors with an `it` target, and match the expected method shape. This should not break any current, valid usages. With this macro in place, `times` for nullary methods was simplified, and the `UnknownMethod` exception removed.

In addition, the docs were augmented with discussion around the mutability semantics of the API, clarifying the rationale behind the functional feel in front of a mutable implementation and guiding users towards better test architectures.

### What's Changed
* Add mutation discussion to guide by @bdmendes in https://github.com/bdmendes/smockito/pull/204
* Check for sane method selection at compile time by @bdmendes in https://github.com/bdmendes/smockito/pull/206
* Rework times to match via name and introduce matched method shape check by @bdmendes in https://github.com/bdmendes/smockito/pull/210

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.6.0...v2.7.0

## 2.6.0 - 2026-04-10

This release makes the mock itself available in the context of a stub via `it`, improving the mocking experience for method chains.

### What's Changed
* Simplify docs a bit by @bdmendes in https://github.com/bdmendes/smockito/pull/195
* Allow self-references in stubs by @bdmendes in https://github.com/bdmendes/smockito/pull/197

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.5.3...v2.6.0

## 2.5.3 - 2026-03-14

Starting from this release, Smockito spies will fall back to a Mockito `mock` with a default delegating answer when a real Mockito spy cannot be created. Most notably, this enables spying on lambdas. Existing valid usages are unaffected.

### What's Changed
* Implement spies via default forward answer by @bdmendes in https://github.com/bdmendes/smockito/pull/188
* Minimize diff with 2.5.2 by @bdmendes in https://github.com/bdmendes/smockito/pull/189
* Publish site on release step by @bdmendes in https://github.com/bdmendes/smockito/pull/190

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.5.2...v2.5.3

## 2.5.2 - 2026-03-12

This release updates the Mockito backend to version 5.23 and makes exception constructors package-private, as they are not meant to be instantiated by users or otherwise expected in any way. In addition, the Scaladoc is now hosted via GH Pages, which should improve its availability and loading times.

### What's Changed
* Make SmockitoException constructor package-private by @bdmendes in https://github.com/bdmendes/smockito/pull/167
* Host Scaladoc via GH Pages by @bdmendes in https://github.com/bdmendes/smockito/pull/178
* Update mockito-core to 5.23.0 by @scala-steward in https://github.com/bdmendes/smockito/pull/185

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.5.1...v2.5.2

## 2.5.1 - 2026-01-31

This release fixes an edge case related to the autoboxing of primitives and improves error messages.

### What's Changed
* Allow primitive stubs on method signature search by @bdmendes in https://github.com/bdmendes/smockito/pull/161
* Introduce `UnexpectedType` exception by @bdmendes in https://github.com/bdmendes/smockito/pull/162
* Improve type error exception messages by @bdmendes in https://github.com/bdmendes/smockito/pull/164

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.5.0...v2.5.1

## 2.5.0 - 2026-01-25

This release adds support for mocking methods with by-name parameters. In the perspective of the user, the usage looks like any other one whose eta-expansion was explicitly provided; behind the scenes, Smockito calls the compiled `Function0` automatically each time a by-name argument is referenced, e.g. in stub executions or `calls`.

### What's Changed
* Fix handling of by-name parameters by @bdmendes in https://github.com/bdmendes/smockito/pull/152

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.4.0...v2.5.0

## 2.4.0 - 2026-01-14

This release refines the `onCall` signature to accept a partial function, throwing `UnexpectedCallNumber` automatically on unhandled call numbers. This means that one may now provide different stubs for each call while implicitly asserting that a method was called a certain number of times.

Additionally, the docs and tests were improved to tackle more use cases.

### What's Changed
* Make DefaultAnswer an object by @bdmendes in https://github.com/bdmendes/smockito/pull/137
* Add FAQ section to docs by @bdmendes in https://github.com/bdmendes/smockito/pull/138
* Test `object` mocks and update docs for them by @bdmendes in https://github.com/bdmendes/smockito/pull/144
* Test polymorphic methods by @bdmendes in https://github.com/bdmendes/smockito/pull/145
* Preserve stack trace for UnknownMethod by @bdmendes in https://github.com/bdmendes/smockito/pull/147
* Allow partiality on onCall by @bdmendes in https://github.com/bdmendes/smockito/pull/149

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.3.1...v2.4.0

## 2.3.1 - 2025-12-19

This release bumps Mockito to version 5.21. In addition, the documentation was vastly improved. Check out the new [microsite](https://javadoc.io/doc/com.bdmendes/smockito_3/latest/docs/index.html)!

### What's Changed
* Bump Mockito to 5.21 by @bdmendes in https://github.com/bdmendes/smockito/pull/126
* Simplify docs and hide MockedMethod extensions by @bdmendes in https://github.com/bdmendes/smockito/pull/129
* Bootstrap microsite by @bdmendes in https://github.com/bdmendes/smockito/pull/130
* Complete microsite and update doc refs by @bdmendes in https://github.com/bdmendes/smockito/pull/131

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.3.0...v2.3.1

## 2.3.0 - 2025-12-03

This release introduces the `spy` convenience method that delegates to a Mockito spy, returning a `Spy[T]`. In the Smockito land, a `Spy[T]` is also a `Mock[T]`, which means that you can use the same `on`, `calls` and `times` methods to set up stubs and reason about interactions, while retaining a real instance behavior. Bear in mind that setting up stubs on spied instances is effectively partial mocking which is generally discouraged, and that a spy is not the same as forwarding all methods to a real instance – it is a deep copy of the real instance.

In addition, this release updates the Scala version to 3.3.7.

### What's Changed
* Bump Scala to 3.3.7 by @bdmendes in https://github.com/bdmendes/smockito/pull/114
* Introduce Spy by @bdmendes in https://github.com/bdmendes/smockito/pull/123

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.2.1...v2.3.0

## 2.2.1 - 2025-09-28

This release updates the underlying Mockito version and fixes an edge case related with implicit capturing in eta-expanded methods.

### What's Changed
* Catch specific exception on call orders by @bdmendes in https://github.com/bdmendes/smockito/pull/102
* Extract verifies utility by @bdmendes in https://github.com/bdmendes/smockito/pull/103
* Update mockito-core to 5.20.0 by @scala-steward in https://github.com/bdmendes/smockito/pull/107

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.2.0...v2.2.1

## 2.2.0 - 2025-08-24

This release changes the `onCall` signature to require a `Int => Pack[A] => R` instead of a `Int => R`. This should enable more use cases and discourage the liberal usage of it instead of `on`.

### What's Changed
* Use AtomicInteger on onCall by @bdmendes in https://github.com/bdmendes/smockito/pull/97
* Require function in `onCall` by @bdmendes in https://github.com/bdmendes/smockito/pull/98

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.1.0...v2.2.0

## 2.1.0 - 2025-08-24

This feature release adds an `onCall` convenience method to set up a stub that receives the call number instead of the method arguments, which might be useful when simulating transient failures. Besides this, there are new methods for reasoning about invocation orders on a mock — `calledBefore` and `calledAfter`.

### What's Changed
* Add `onCall` method by @bdmendes in https://github.com/bdmendes/smockito/pull/92
* Add `calledBefore` method by @bdmendes in https://github.com/bdmendes/smockito/pull/93

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v2.0.0...v2.1.0

## 2.0.0 - 2025-08-22

Smockito has been stable for a couple of weeks, benefiting from real-world usage and several bug fixes since 1.0. Now, it’s ready for an API update, a change significant enough to justify a major version bump.

The first breaking change is related to the behavior of unstubbed methods. Previously, we relied on the default sentinel Mockito answers (e.g., `false` for methods returning `Boolean` or generically `null`). While this led to terse mocking, especially for side-effectful methods, it was also confusing and could hide implementation issues if unexpected. Starting from this release, we'll throw with an `UnstubbedMethod` exception, pointing to the method name and received arguments to aid the migration and guide the user towards explicitly setting up a stub for all methods expected to be called.

Secondly, Smockito will no longer check for repeated stubbing. While useful, this was not always possible and forced the introduction of a mode parameter, which complicated test model hierarchies. As such, the `SmockitoMode` concept is now retired and `Smockito` is again a simple trait with no parameters.

At last - a new feature! `real` allows dispatching to the real implementation, which in Scala is very useful to preserve the implementation of adapter methods in traits. Refer to the README for a more detailed explanation.

An issue related to capturing default arguments was also fixed.

Happy mocking!

### What's Changed
* Fix default args by @bdmendes in https://github.com/bdmendes/smockito/pull/80
* Remove relaxed mode by @bdmendes in https://github.com/bdmendes/smockito/pull/83
* Remove unstubbed verification by @bdmendes in https://github.com/bdmendes/smockito/pull/84
* Default to throwing on unstubbed methods by @bdmendes in https://github.com/bdmendes/smockito/pull/88
* Add real implementation and document more by @bdmendes in https://github.com/bdmendes/smockito/pull/89

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v1.3.3...v2.0.0

## 1.3.3 - 2025-08-16

This is a maintenance release that mostly just aligns Smockito with `mockito-core` 5.19.0. In the meantime, some messages and documentation got improved.

### What's Changed
* Remove unused variables and imports by @bdmendes in https://github.com/bdmendes/smockito/pull/63
* Use optional braces around parameters syntax by @bdmendes in https://github.com/bdmendes/smockito/pull/65
* Improve unknown method error message by @bdmendes in https://github.com/bdmendes/smockito/pull/68
* Add more use cases and opinions to the README by @bdmendes in https://github.com/bdmendes/smockito/pull/69
* Update mockito-core to 5.19.0 by @scala-steward in https://github.com/bdmendes/smockito/pull/71

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v1.3.2...v1.3.3

## 1.3.2 - 2025-08-08

Even though the `mode` value has to be public due to Scala rules, this patch makes naming clashes less likely by renaming it to `smockitoMode`.

### What's Changed
* Rename mode value to avoid clashes by @bdmendes in https://github.com/bdmendes/smockito/pull/60

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v1.3.1...v1.3.2

## 1.3.1 - 2025-08-07

This release fixes an issue related to stub overrides in relaxed mode.

### What's Changed
* Fix null arg lookup in relaxed mode by @bdmendes in https://github.com/bdmendes/smockito/pull/58

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v1.3.0...v1.3.1

## 1.3.0 - 2025-08-07

Starting from this release, Smockito will prevent circumventing the API by making sure the received method exists on the mock class type. This is especially relevant since eta-expansion on methods with contextual parameters may capture givens in scope, which is rarely what the user wants and would raise an internal Mockito exception due to shape differences.

Besides this, an issue related to erasure of contextual parameter types was fixed.

### What's Changed
* Fix reason about contextual params by @bdmendes in https://github.com/bdmendes/smockito/pull/53
* Verify unknown method by @bdmendes in https://github.com/bdmendes/smockito/pull/54

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v1.2.5...v1.3.0

## 1.2.5 - 2025-08-06

Because the JVM is full of surprises, this release fixes an edge case where the lazy evaluation of a mock would raise an internal Mockito exception.

### What's Changed
* Fix Matcher initialization before mock by @bdmendes in https://github.com/bdmendes/smockito/pull/51

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v1.2.4...v1.2.5

## 1.2.4 - 2025-08-05

This release refines the `on` method signature. There are no changes in usage, but the updated definition should provide better compatibility with language servers and IDEs, particularly IntelliJ.

### What's Changed
* Simplify stub return witness by @bdmendes in https://github.com/bdmendes/smockito/pull/48

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v1.2.3...v1.2.4

## 1.2.3 - 2025-08-03

This release makes `Mock[T]` covariant in `T`, which should enable even more use cases (e.g., abstract mock set-ups). In addition, integration with effect systems is now documented.

### What's Changed
* Make Mock covariant in T by @bdmendes in https://github.com/bdmendes/smockito/pull/43
* Document and test effect systems integration by @bdmendes in https://github.com/bdmendes/smockito/pull/44

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v1.2.2...v1.2.3

## 1.2.2 - 2025-08-02

This release includes internal optimizations and improved documentation, namely on how to stub class values and methods with contextual parameters.

### What's Changed
* Unify tuple mapper by @bdmendes in https://github.com/bdmendes/smockito/pull/35
* Test mocking values and tuple mapper by @bdmendes in https://github.com/bdmendes/smockito/pull/37
* Remove duplicate arg type params by @bdmendes in https://github.com/bdmendes/smockito/pull/38
* Document value stubbing by @bdmendes in https://github.com/bdmendes/smockito/pull/39
* Document stubbing methods with contextuals by @bdmendes in https://github.com/bdmendes/smockito/pull/40

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v1.2.1...v1.2.2

## 1.2.1 - 2025-07-31

This release makes it possible to load Smockito as a Java Agent even if Mockito is not in the class path.

### What's Changed
* Piggyback to Mockito agent via reflection by @bdmendes in https://github.com/bdmendes/smockito/pull/31

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v1.2.0...v1.2.1

## 1.2.0 - 2025-07-21

This release updates the API for unary methods. Instead of using `Tuple1[A]`, you should now work directly with `A`. This change improves clarity and reduces coupling with internal representations.

Smockito also now prevents using `calls` on nullary methods at compile time. Please use `times` instead.

### What's Changed
* Introduce proxy `Pack` type to simplify mocking unary functions by @bdmendes in https://github.com/bdmendes/smockito/pull/25
* Disallow calls on nullary methods by @bdmendes in https://github.com/bdmendes/smockito/pull/26

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v1.1.1...v1.2.0

## 1.1.1 - 2025-07-20

This release adds a `forward` method on `Mock[T]` to quickly stub a method that forwards to a real instance. This is somewhat similar to a Mockito `spy`.

### What's Changed
* Add a forward method for spying by @bdmendes in https://github.com/bdmendes/smockito/pull/22

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v1.1.0...v1.1.1

## 1.1.0 - 2025-07-19

This release adds a parameter to the `Smockito` trait named `mode`, with default value `Strict`. By changing it to `Relaxed`, Smockito will refrain from performing its opinionated soundness verifications. This might be useful when migrating from other mocking frameworks that incentivize a different test architecture.

In addition, `Mock[T]` is now a proper subtype of `T`, rather than being implicitly converted to `T` as needed. This change avoids previously encountered quirks when overriding a field of type `T` with a `Mock[T]`.

### What's Changed
* Remove some unneeded `ClassTag` and `Tuple.Size` requirements by @bdmendes in https://github.com/bdmendes/smockito/pull/10
* Make Mock[T] a proper subtype of T by @bdmendes in https://github.com/bdmendes/smockito/pull/12
* Allow disabling strict mode by @bdmendes in https://github.com/bdmendes/smockito/pull/13

**Full Changelog**: https://github.com/bdmendes/smockito/compare/v1.0.0...v1.1.0

## 1.0.0 - 2025-07-12

Smockito is a tiny Scala facade for Mockito. In this first release, it provides a `Mock` type, that wraps a raw Mockito instance, with a `on`, `calls` and `times` methods, that desugar into `when` and `verify` Mockito calls, respectively, at the call site.
