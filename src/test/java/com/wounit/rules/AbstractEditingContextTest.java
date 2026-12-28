/**
 * Copyright (C) 2009 hprange <hprange@gmail.com>
 * 
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at
 * 
 * http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */
// Modifications copyright (C) 2026 Logic Squad.

package com.wounit.rules;

import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.CoreMatchers.startsWith;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.net.URL;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestInstances;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import com.webobjects.eoaccess.EOAttribute;
import com.webobjects.eoaccess.EOEntity;
import com.webobjects.eoaccess.EOModel;
import com.webobjects.eoaccess.EOModelGroup;
import com.webobjects.eocontrol.EOEditingContext;
import com.webobjects.eocontrol.EOEnterpriseObject;
import com.webobjects.foundation.NSArray;
import com.wounit.model.FooEntity;
import com.wounit.model.FooEntityWithRequiredField;
import com.wounit.stubs.StubTestCase;
import com.wounit.utils.WOUnitEditingContextFactory;

import er.extensions.eof.ERXEC;
import er.extensions.eof.ERXEOAccessUtilities;
import er.extensions.foundation.ERXProperties;

@ExtendWith(MockitoExtension.class)
public abstract class AbstractEditingContextTest {
    protected static final String TEST_MODEL_NAME = "Test";

    @Mock
    private AnnotationProcessor mockProcessor;

    @Mock
    protected ExtensionContext mockExtensionContext;

    @Mock
    private TestInstances mockTestInstances;

    @Test
    public void alwaysConfigureWOUnitBundleFactory() throws Exception {
	System.clearProperty("NSBundleFactories");

	initEditingContext();

	String factories = System.getProperty("NSBundleFactories");

	assertThat(factories, is("(com.wounit.foundation.WOUnitBundleFactory)"));
    }

    @Test
    public void alwaysEnableNSProjectBundleConfiguration() throws Exception {
	System.setProperty("NSProjectBundleEnabled", "false");

	initEditingContext(TEST_MODEL_NAME);

	String property = System.getProperty("NSProjectBundleEnabled");

	assertThat(property, is("true"));
    }

    @Test
    public void cannotInsertMockMadeWithDefaultMockMaker() throws Exception {
	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	editingContext.before();

	// Mockito 5's default mock maker is the inline one
	FooEntity mockFoo = mock(FooEntity.class);

	assertThrows(RuntimeException.class, () -> editingContext.insertObject(mockFoo),
		"A mock made with the default mock maker can be inserted now, so the README's advice to make it with the subclass mock maker needs another look.");

	editingContext.after();
    }

    @ParameterizedTest
    @ValueSource(strings = { "entityName", "toOneRelationshipKeys", "toManyRelationshipKeys" })
    public void cannotSaveChangesWithMockInsertedThatLacksOneStub(String missingStub) throws Exception {
	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	editingContext.before();

	FooEntity mockFoo = mock(FooEntity.class, withSettings().mockMaker(MockMakers.SUBCLASS));

	// Lenient, because the check stops at the first answer that's missing
	if (!"entityName".equals(missingStub)) {
	    lenient().when(mockFoo.entityName()).thenReturn(FooEntity.ENTITY_NAME);
	}

	if (!"toOneRelationshipKeys".equals(missingStub)) {
	    lenient().when(mockFoo.toOneRelationshipKeys()).thenReturn(NSArray.emptyArray());
	}

	if (!"toManyRelationshipKeys".equals(missingStub)) {
	    lenient().when(mockFoo.toManyRelationshipKeys()).thenReturn(NSArray.emptyArray());
	}

	editingContext.insertObject(mockFoo);

	IllegalStateException exception = assertThrows(IllegalStateException.class, () -> editingContext.saveChanges());

	assertThat(exception.getMessage(), startsWith("Cannot save changes while an inserted object has no entity name or no relationship keys."));

	editingContext.after();
    }

    @Test
    public void cannotSaveChangesWithMockInsertedWithUnknownEntityName() throws Exception {
	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	editingContext.before();

	FooEntity mockFoo = mock(FooEntity.class, withSettings().mockMaker(MockMakers.SUBCLASS));

	when(mockFoo.entityName()).thenReturn("UnknownEntity");
	when(mockFoo.toOneRelationshipKeys()).thenReturn(NSArray.emptyArray());
	when(mockFoo.toManyRelationshipKeys()).thenReturn(NSArray.emptyArray());

	editingContext.insertObject(mockFoo);

	FooEntityWithRequiredField foo = FooEntityWithRequiredField.createFooEntityWithRequiredField(editingContext, 1);

	IllegalStateException exception = assertThrows(IllegalStateException.class, () -> editingContext.saveChanges());

	assertThat(exception.getMessage(), is("Cannot save changes while an inserted object is of the entity 'UnknownEntity', which isn't in any loaded model. If the object is a mock, check the name that its entityName() stub returns."));

	// The save must fail before it saves anything
	assertThat(editingContext.insertedObjects().size(), is(2));
	assertThat(editingContext.globalIDForObject(mockFoo), notNullValue());
	assertThat(editingContext.globalIDForObject(foo).isTemporary(), is(true));

	editingContext.after();
    }

    @Test
    public void cannotSaveChangesWithUnstubbedMockInserted() throws Exception {
	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	editingContext.before();

	// A mock has no entity name or relationship keys until they're stubbed
	FooEntity mockFoo = mock(FooEntity.class, withSettings().mockMaker(MockMakers.SUBCLASS));

	editingContext.insertObject(mockFoo);

	IllegalStateException exception = assertThrows(IllegalStateException.class, () -> editingContext.saveChanges());

	assertThat(exception.getMessage(), is("Cannot save changes while an inserted object has no entity name or no relationship keys. If the object is a mock, stub entityName(), toOneRelationshipKeys() and toManyRelationshipKeys()."));

	editingContext.after();
    }

    @Test
    public void clearEditingContextChangesAfterTestExecution() throws Exception {
	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	editingContext.before();

	FooEntity foo = FooEntity.createFooEntity(editingContext);

	foo.setBar("test");

	editingContext.saveChanges();

	editingContext.after();

	editingContext = initEditingContext(TEST_MODEL_NAME);

	NSArray<FooEntity> result = FooEntity.fetchAllFooEntities(editingContext);

	assertThat(result.isEmpty(), is(true));
    }

    @Test
    public void createAndInsertObjectForFieldAnnotatedWithUnderTest() throws Exception {
	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	StubTestCase mockTestCase = new StubTestCase();

	editingContext.processor = new AnnotationProcessor(mockTestCase);

	editingContext.before();

	EOEnterpriseObject objectUnderTest = mockTestCase.objectUnderTest();

	assertThat(objectUnderTest, notNullValue());

	@SuppressWarnings("unchecked")
	NSArray<EOEnterpriseObject> insertedObjects = editingContext.insertedObjects();

	assertThat(insertedObjects, hasItem(objectUnderTest));
    }

    protected abstract AbstractEditingContextRule createEditingContext(String... modelNames);

    @Test
    public void disposeEditingContextAfterTestExecution() throws Throwable {
	AbstractEditingContextRule editingContext = Mockito.spy(initEditingContext(TEST_MODEL_NAME));

	editingContext.before();

	Mockito.verify(editingContext, Mockito.times(0)).disposeImpl();

	editingContext.after();

	Mockito.verify(editingContext, Mockito.times(1)).disposeImpl();
    }

	@Test
	public void ignoreCallToEditingContextDisposeByTheCodeUnderTest() throws Throwable {
		AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

		editingContext.before();

		try {
			editingContext.dispose();

			editingContext.after();
		} catch (Exception exception) {
			fail("Call to EOEditingContext.dispose should be ignored.");
		}
	}

    @Test
    public void doNotRemoveModelsNotLoadedByTheEditingContextRule() throws Throwable {
	URL url = getClass().getResource("/" + TEST_MODEL_NAME + ".eomodeld");

	EOModelGroup.defaultGroup().addModelWithPathURL(url);

	AbstractEditingContextRule editingContext = initEditingContext();

	editingContext.before();
	editingContext.after();

	assertThat(EOModelGroup.defaultGroup().modelNamed(TEST_MODEL_NAME), notNullValue());
    }

    @Test
    public void enablePrototypesOverriding() throws Exception {
	ERXProperties.setStringForKey("com.webobjects.eoaccess.ERXModel", "er.extensions.ERXModelGroup.modelClassName");
	ERXProperties.setStringForKey("true", "er.extensions.ERXModel.useExtendedPrototypes");
	ERXProperties.setStringForKey("false", "er.extensions.ERXModelGroup.flattenPrototypes");

	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	EOEntity entity = ERXEOAccessUtilities.entityNamed(editingContext, "ExtendedPrototypeEntity");

	EOAttribute attribute = entity.attributeNamed("extendedAttribute");

	assertThat(attribute.scale(), is(6));

	ERXProperties.removeKey("er.extensions.ERXModelGroup.modelClassName");
	ERXProperties.removeKey("er.extensions.ERXModel.useExtendedPrototypes");
	ERXProperties.removeKey("er.extensions.ERXModelGroup.flattenPrototypes");
    }

    @Test
    public void ensureEditingContextCleanUpIsTriggeredAfterEachTest() throws Exception {
	AbstractEditingContextRule editingContext = spy(initEditingContext(TEST_MODEL_NAME));

	givenTestInstances(new StubTestCase());

	editingContext.beforeEach(mockExtensionContext);
	editingContext.afterEach(mockExtensionContext);

	verify(editingContext).after();
    }

    @Test
    public void ensureEditingContextInitializationIsTriggeredBeforeEachTest() throws Exception {
	AbstractEditingContextRule editingContext = spy(initEditingContext(TEST_MODEL_NAME));

	givenTestInstances(new StubTestCase());

	editingContext.beforeEach(mockExtensionContext);

	verify(editingContext).before();

	editingContext.afterEach(mockExtensionContext);
    }

    @Test
    public void ensureTestInstanceIsProcessedBeforeEachTest() throws Exception {
	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	StubTestCase testCase = new StubTestCase();

	givenTestInstances(testCase);

	editingContext.beforeEach(mockExtensionContext);

	assertThat(testCase.objectUnderTest(), notNullValue());

	editingContext.afterEach(mockExtensionContext);
    }

    @Test
    public void exceptionIfCannotFindModel() throws Exception {
	IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> initEditingContext("UnknownModel"));

	assertThat(exception.getMessage(), startsWith("Cannot load model named 'UnknownModel'."));
    }

    private void givenTestInstances(Object... instances) {
	when(mockExtensionContext.getRequiredTestInstances()).thenReturn(mockTestInstances);
	when(mockTestInstances.getAllInstances()).thenReturn(List.of(instances));
    }

    @Test
    public void ignoreExceptionOnEditingContextDisposal() throws Exception {
	AbstractEditingContextRule editingContext = Mockito.spy(initEditingContext(TEST_MODEL_NAME));

	Mockito.doThrow(new NullPointerException("sample exception")).when(editingContext).disposeImpl();

	editingContext.before();

	try {
	    editingContext.after();
	} catch (Exception exception) {
	    fail("should not throw an exception");
	}
    }

    protected final AbstractEditingContextRule initEditingContext(String... modelNames) {
	AbstractEditingContextRule editingContext = createEditingContext(modelNames);

	editingContext.processor = mockProcessor;

	return editingContext;
    }

    @Test
    public void insertMockMadeWithSubclassMockMaker() throws Exception {
	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	editingContext.before();

	// What the README tells users to do when a mock has to be inserted
	FooEntity mockFoo = mock(FooEntity.class, withSettings().mockMaker(MockMakers.SUBCLASS));

	when(mockFoo.bar()).thenReturn("stubbed");

	editingContext.insertObject(mockFoo);

	@SuppressWarnings("unchecked")
	NSArray<EOEnterpriseObject> insertedObjects = editingContext.insertedObjects();

	assertThat(insertedObjects, hasItem(mockFoo));
	assertThat(mockFoo.bar(), is("stubbed"));

	editingContext.after();
    }

    @Test
    public void loadMoreThanOneModel() throws Exception {
	initEditingContext(TEST_MODEL_NAME, "AnotherTest");

	EOModel result = EOModelGroup.defaultGroup().modelNamed(TEST_MODEL_NAME);

	assertThat(result, notNullValue());

	result = EOModelGroup.defaultGroup().modelNamed("AnotherTest");

	assertThat(result, notNullValue());
    }

    @Test
    public void loadOneModel() throws Exception {
	initEditingContext(TEST_MODEL_NAME);

	EOModel result = EOModelGroup.defaultGroup().modelNamed(TEST_MODEL_NAME);

	assertThat(result, notNullValue());
    }

    @Test
    public void loadOneModelInsideResourcesFolder() throws Exception {
	initEditingContext("AnotherTest");

	EOModel result = EOModelGroup.defaultGroup().modelNamed("AnotherTest");

	assertThat(result, notNullValue());
    }

    @Test
    public void lockEditingContextBeforeRunningTheTestCase() throws Exception {
	AbstractEditingContextRule editingContext = spy(initEditingContext());

	verify(editingContext, times(0)).lock();

	editingContext.before();

	verify(editingContext, times(1)).lock();
    }

    @Test
    public void removeModelsLoadedByTheTemporaryEditingContextAfterTestExecution() throws Throwable {
	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	editingContext.before();
	editingContext.after();

	assertThat(EOModelGroup.defaultGroup().modelNamed(TEST_MODEL_NAME), nullValue());
    }

    @Test
    public void replaceDefaultERXECFactoryByWOUnitEditingContextFactoryBeforeRunningTests() throws Exception {
	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	editingContext.before();

	assertThat(ERXEC.newEditingContext(), is((EOEditingContext) editingContext));

	editingContext.after();
    }

    @Test
    public void revertToDefaultERXECFactoryAfterRunningTests() throws Exception {
	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	editingContext.before();
	editingContext.after();

	assertThat(ERXEC._factory(), not(instanceOf(WOUnitEditingContextFactory.class)));
    }

    @Test
    public void saveChangesWithStubbedMockInserted() throws Exception {
	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	editingContext.before();

	FooEntity mockFoo = mock(FooEntity.class, withSettings().mockMaker(MockMakers.SUBCLASS));

	// What the README tells users to stub when a test saves with a mock inserted
	when(mockFoo.entityName()).thenReturn(FooEntity.ENTITY_NAME);
	when(mockFoo.toOneRelationshipKeys()).thenReturn(NSArray.emptyArray());
	when(mockFoo.toManyRelationshipKeys()).thenReturn(NSArray.emptyArray());

	editingContext.insertObject(mockFoo);

	FooEntityWithRequiredField foo = FooEntityWithRequiredField.createFooEntityWithRequiredField(editingContext, 1);

	foo.setFooEntityRelationship(mockFoo);

	editingContext.saveChanges();

	assertThat(editingContext.insertedObjects().isEmpty(), is(true));
	assertThat(editingContext.globalIDForObject(mockFoo).isTemporary(), is(false));
	assertThat(editingContext.globalIDForObject(foo).isTemporary(), is(false));

	editingContext.after();
    }

    @AfterEach
    public void tearDown() {
	EOModelGroup modelGroup = EOModelGroup.defaultGroup();

	EOModel model = modelGroup.modelNamed(TEST_MODEL_NAME);

	if (model != null) {
	    modelGroup.removeModel(model);
	}
    }

    @Test
    public void unlockEditingContextAfterRunningTheTestCase() throws Exception {
	AbstractEditingContextRule editingContext = spy(initEditingContext());

	editingContext.before();

	verify(editingContext, times(0)).unlock();

	editingContext.after();

	// The internal disposal logic calls the unlock too
	verify(editingContext, times(2)).unlock();
    }
}
