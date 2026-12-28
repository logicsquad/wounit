<!--
Copyright (C) 2026 Logic Squad

Licensed under the Apache License, Version 2.0 (the "License"); you may not
use this file except in compliance with the License. You may obtain a copy of
the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
License for the specific language governing permissions and limitations under
the License.
-->

Changelog
=========

2.2 (unreleased)
----------------

* `MockEditingContext.insertSavedObject()` rejects an object that has
  no entity name, such as a mock whose `entityName()` isn't stubbed,
  with an `IllegalArgumentException` that says what to stub. It used to
  fail with a `NullPointerException`. The README shows how to register
  a mock as saved.
  ([#29](https://github.com/logicsquad/wounit/issues/29))
* `MockEditingContext.insertSavedObject()` rejects an object whose
  entity isn't in any loaded model, with an `IllegalArgumentException`
  that names the entity. It used to fail with a `NullPointerException`.
  ([#31](https://github.com/logicsquad/wounit/issues/31))
* A fetch in `MockEditingContext` returns a mock of the fetched entity
  once the mock's `entityName()` is stubbed. It used to leave mocks out.
  ([#30](https://github.com/logicsquad/wounit/issues/30))
* `saveChanges()` fails with an `IllegalStateException` that says what
  to stub when an inserted mock has no entity name or relationship
  keys. It used to fail with a `NullPointerException` from inside EOF.
  ([#32](https://github.com/logicsquad/wounit/issues/32))
* `saveChanges()` rejects an inserted object whose entity isn't in any
  loaded model, with an `IllegalStateException` that names the entity.
  `MockEditingContext` used to save and then fail with a
  `NullPointerException`.
  ([#33](https://github.com/logicsquad/wounit/issues/33))

2.1 (2026-10-23)
----------------

* An editing context that all the tests of a class would share, because
  it's registered in a `static` field or the class has a per-class test
  instance lifecycle, fails the class before its first test, with a
  `WOUnitException` that says how to register it instead. Every test
  after the first used to fail with an error from EOF.
  ([#19](https://github.com/logicsquad/wounit/issues/19))
* In a `@Nested` test, WOUnit fills the `@UnderTest` and `@Dummy`
  fields of the enclosing classes too, instead of leaving them `null`.
  A field gets its object from the editing context that its own class
  registers, or else from the nearest enclosing class's.
  ([#18](https://github.com/logicsquad/wounit/issues/18))
* WOUnit sets the `NSProjectBundleEnabled` and `NSBundleFactories`
  properties as soon as JUnit's launcher opens a session, before any
  test class loads, as well as when it creates an editing context. A
  test class that initialises `NSBundle` first, for example by
  constructing a component, no longer leaves the rest of the run
  without your project's bundle. If your build sets the two properties
  as system properties to avoid this, you can remove them.
  ([#14](https://github.com/logicsquad/wounit/issues/14))
* An EOModel that WOUnit loads again for a later test gives its
  enterprise objects the entities of that load. Wonder registers class
  descriptions only once per model name, so the objects used to
  describe the entities of the model's first load: a change a test made
  to the model through `EOModelGroup` didn't reach them, changes to the
  first load carried over into later tests, and test classes that
  switched partial entities on and off failed in one JVM. WOUnit now
  makes Wonder forget the earlier load first.
  ([#10](https://github.com/logicsquad/wounit/issues/10))

2.0 (2026-09-24)
----------------

WOUnit 2.0 is rebuilt for JUnit Jupiter and Java 21. The README's
[migration notes](https://github.com/logicsquad/wounit#migrating-from-wounit-15)
explain how to move from 1.5.

* WOUnit is published to Maven Central as `net.logicsquad:wounit`,
  instead of `com.wounit:wounit` on WOCommunity's repository. Its Java
  packages haven't changed.
  ([#7](https://github.com/logicsquad/wounit/issues/7))
* WOUnit requires Java 21. ([#1](https://github.com/logicsquad/wounit/issues/1))
* `MockEditingContext` and `TemporaryEditingContext` are JUnit Jupiter
  extensions: register them with `@RegisterExtension` instead of `@Rule`.
  JUnit 4 is no longer supported.
  ([#3](https://github.com/logicsquad/wounit/issues/3))
* WOUnit uses your project's Wonder and WebObjects instead of bringing
  its own, and is built and tested against Wonder 7.4. If you use
  `TemporaryEditingContext`, add `wonder.eoadaptors:JavaMemoryAdaptor` to
  your test dependencies.
  ([#11](https://github.com/logicsquad/wounit/issues/11))
* WOUnit depends on `org.hamcrest:hamcrest` 3.0 instead of
  `hamcrest-core` 1.3. Wonder's JUnit 4 dependency brings
  `hamcrest-core` 1.3 back, so exclude it, as the README shows.
  ([#2](https://github.com/logicsquad/wounit/issues/2))
* WOUnit's `@Spy` support works with Mockito 5, whether or not the test
  uses `MockitoExtension`. An enterprise object mocked with `mock()`
  needs Mockito's subclass mock maker to be inserted into an editing
  context. ([#6](https://github.com/logicsquad/wounit/issues/6))
* WOUnit logs its warnings through SLF4J instead of printing them to
  `System.out`. It uses your project's `slf4j-api`, and works with
  SLF4J 1.7 and 2.x. ([#8](https://github.com/logicsquad/wounit/issues/8))
* A missing EOModel fails with an `IllegalArgumentException` again on
  Java 9 and later, instead of a `ClassCastException`. Its message now
  suggests a similarly named model and lists the available models,
  which WOUnit used to print to the console instead.
  ([#5](https://github.com/logicsquad/wounit/issues/5))
