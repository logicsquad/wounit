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

import static er.extensions.eof.ERXEOControlUtilities.primaryKeyObjectForObject;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.junit.jupiter.MockitoExtension;

import com.webobjects.eoaccess.EOModelGroup;
import com.webobjects.eocontrol.EOEditingContext;
import com.webobjects.eocontrol.EOEnterpriseObject;
import com.webobjects.eocontrol.EOFetchSpecification;
import com.webobjects.eocontrol.EOGlobalID;
import com.webobjects.eocontrol.EOKeyGlobalID;
import com.webobjects.eocontrol.EOObjectStoreCoordinator;
import com.webobjects.eocontrol.EOQualifier;
import com.webobjects.foundation.NSArray;
import com.webobjects.foundation.NSDictionary;
import com.wounit.model.DifferentClassNameForEntity;
import com.wounit.model.FooEntity;
import com.wounit.model.FooEntityWithRequiredField;
import com.wounit.model.LongPKEntity;
import com.wounit.model.StubEntity;
import com.wounit.model.SubFooEntity;
import com.wounit.stubs.StubTestCase;

import er.extensions.eof.ERXFetchSpecification;
import er.extensions.eof.ERXQ;
import er.extensions.eof.ERXS;

/**
 * @author <a href="mailto:hprange@gmail.com">Henrique Prange</a>
 */
@ExtendWith(MockitoExtension.class)
public class TestMockEditingContext extends AbstractEditingContextTest {
    @Mock
    private EOFetchSpecification mockFetchSpecification;

    @Test
    public void allowToUseRawRowsWhenUseFetchSpecification() throws Exception {
	MockEditingContext editingContext = (MockEditingContext) initEditingContext(TEST_MODEL_NAME);

	FooEntity fooEntity = editingContext.createSavedObject(FooEntity.class);
	fooEntity.setBar("Bar");
	fooEntity.setType(1);

	ERXFetchSpecification<FooEntity> fs = new ERXFetchSpecification<FooEntity>(FooEntity.ENTITY_NAME, null, null);
	fs.setFetchesRawRows(true);
	fs.setRawRowKeyPaths(FooEntity.BAR_KEY, FooEntity.TYPE_KEY);

	NSArray<NSDictionary<String, Object>> fetchedRawRows = fs.fetchRawRows(editingContext);

	NSDictionary<String, Object> fooRawRow = fetchedRawRows.get(0);

	assertThat((String) fooRawRow.objectForKey(FooEntity.BAR_KEY), is("Bar"));
	assertThat((Integer) fooRawRow.objectForKey(FooEntity.TYPE_KEY), is(1));
    }

    @Test
    public void allowToUseRawRowsWithLimitWhenUseFetchSpecification() throws Exception {
	MockEditingContext editingContext = (MockEditingContext) initEditingContext(TEST_MODEL_NAME);

	FooEntity fooEntity = editingContext.createSavedObject(FooEntity.class);
	fooEntity.setBar("Bar");

	FooEntity otherFooEntity = editingContext.createSavedObject(FooEntity.class);
	otherFooEntity.setBar("Bar2");

	ERXFetchSpecification<FooEntity> fs = new ERXFetchSpecification<FooEntity>(FooEntity.ENTITY_NAME, null, null);
	fs.setFetchesRawRows(true);
	fs.setRawRowKeyPaths(FooEntity.BAR_KEY, FooEntity.TYPE_KEY);
	fs.setFetchLimit(1);

	NSArray<NSDictionary<String, Object>> fetchedRawRows = fs.fetchRawRows(editingContext);

	assertThat(fetchedRawRows.size(), is(1));

	NSDictionary<String, Object> fooRawRow = fetchedRawRows.get(0);

	assertThat((String) fooRawRow.objectForKey(FooEntity.BAR_KEY), is("Bar"));
	assertThat((Integer) fooRawRow.objectForKey(FooEntity.TYPE_KEY), nullValue());
    }

    @Test
    public void allowToUseRawRowsWithRelationshipWhenUseFetchSpecification() throws Exception {
	MockEditingContext editingContext = (MockEditingContext) initEditingContext(TEST_MODEL_NAME);

	FooEntity fooEntity = editingContext.createSavedObject(FooEntity.class);
	fooEntity.setBar("Bar");

	FooEntityWithRequiredField fooEntityWithRequiredField = editingContext.createSavedObject(FooEntityWithRequiredField.class);
	fooEntityWithRequiredField.setRequired(4);
	fooEntityWithRequiredField.setFooEntityRelationship(fooEntity);

	String BAR_KEY = FooEntityWithRequiredField.FOO_ENTITY_KEY + "." + FooEntity.BAR_KEY;

	ERXFetchSpecification<FooEntityWithRequiredField> fs = new ERXFetchSpecification<FooEntityWithRequiredField>(FooEntityWithRequiredField.ENTITY_NAME, null, null);
	fs.setFetchesRawRows(true);
	fs.setRawRowKeyPaths(FooEntityWithRequiredField.REQUIRED_KEY, BAR_KEY);

	NSArray<NSDictionary<String, Object>> fetchedRawRows = fs.fetchRawRows(editingContext);

	NSDictionary<String, Object> fooRawRow = fetchedRawRows.get(0);

	assertThat((String) fooRawRow.objectForKey(BAR_KEY), is("Bar"));
	assertThat((Integer) fooRawRow.objectForKey(FooEntityWithRequiredField.REQUIRED_KEY), is(4));
    }

    @Test
    public void callAwakeFromInsertionOnMockInstance() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity entity = editingContext.createSavedObject(FooEntity.class);

	assertThat(entity.awakeFromInsertionCount(), is(1));
    }

    @Test
    public void callAwakeFromInsertionOnMockInstanceInsertionWithTemporaryGlobalId() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity entity = new FooEntity();

	editingContext.insertSavedObject(entity);

	assertThat(entity.globalIdDuringAwakeFromInsertion().isTemporary(), is(true));
    }

    @Test
    public void callAwakeFromInsertionOnMockInstanceWithTemporaryGlobalId() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity entity = editingContext.createSavedObject(FooEntity.class);

	assertThat(entity.globalIdDuringAwakeFromInsertion().isTemporary(), is(true));
    }

    @Test
    public void cannotCreateMockInstanceForClassThatCannotBeRecognized() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> editingContext.createSavedObject(StubEntity.class));

	assertThat(exception.getMessage(), is("Cannot create an instance based on the provided class. Please, provide an entity name instead."));
    }

    @Test
    public void cannotCreateMockInstanceForInvalidEntityName() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> editingContext.createSavedObject("InvalidEntityName"));

	assertThat(exception.getMessage(), is("Could not find EOClassDescription for entity name 'InvalidEntityName'."));
    }

    @Test
    public void cannotCreateMockInstanceForNullClass() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> editingContext.createSavedObject((Class<EOEnterpriseObject>) null));

	assertThat(exception.getMessage(), is("Cannot create an instance for a null class."));
    }

    @Test
    public void cannotCreateMockInstanceForNullEntityName() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> editingContext.createSavedObject((String) null));

	assertThat(exception.getMessage(), is("Cannot create an instance for a null entity name."));
    }

    @Test
    public void cannotInsertSavedMockMadeWithDefaultMockMaker() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	// Mockito 5's default mock maker is the inline one
	FooEntity mockFoo = mock(FooEntity.class);

	when(mockFoo.entityName()).thenReturn(FooEntity.ENTITY_NAME);

	assertThrows(RuntimeException.class, () -> editingContext.insertSavedObject(mockFoo),
		"A mock made with the default mock maker can be registered as saved now, so the README's advice to make it with the subclass mock maker needs another look.");
    }

    @Test
    public void cannotInsertSavedMockWithoutEntityName() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity mockFoo = mock(FooEntity.class, withSettings().mockMaker(MockMakers.SUBCLASS));

	IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> editingContext.insertSavedObject(mockFoo));

	assertThat(exception.getMessage(), is("Cannot insert an object without an entity name. If the object is a mock, stub entityName() to return the name of its entity."));
    }

    @Test
    public void cannotInsertSavedMockWithUnknownEntityName() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity mockFoo = mock(FooEntity.class, withSettings().mockMaker(MockMakers.SUBCLASS));

	when(mockFoo.entityName()).thenReturn("UnknownEntity");

	IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> editingContext.insertSavedObject(mockFoo));

	assertThat(exception.getMessage(), is("Cannot insert an object of the entity 'UnknownEntity', which isn't in any loaded model. If the object is a mock, check the name that its entityName() stub returns."));

	// The failed insertion must leave nothing behind, not even a used key
	assertThat(editingContext.ignoredObjects.isEmpty(), is(true));
	assertThat(editingContext.registeredObjects().isEmpty(), is(true));

	FooEntity foo = editingContext.createSavedObject(FooEntity.class);

	assertThat((Integer) ((EOKeyGlobalID) editingContext.globalIDForObject(foo)).keyValues()[0], is(1));
    }

    @Test
    public void clearIgnoredObjectsArrayAfterTestExecution() throws Exception {
	MockEditingContext editingContext = (MockEditingContext) initEditingContext(TEST_MODEL_NAME);

	editingContext.before();

	FooEntity entity = new FooEntity();

	editingContext.insertSavedObject(entity);

	editingContext.after();

	assertThat(editingContext.ignoredObjects.isEmpty(), is(true));
    }

    @Override
    protected AbstractEditingContextRule createEditingContext(String... modelNames) {
	return new MockEditingContext(modelNames);
    }

    @Test
    public void createMockEditingContextWithoutLoadingModels() throws Exception {
	MockEditingContext editingContext = new MockEditingContext();

	assertThat(editingContext, notNullValue());
    }

    @Test
    public void createMockInstanceForClassWithAnotherEntityNameContainingEntityNameProperty() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	DifferentClassNameForEntity result = editingContext.createSavedObject(DifferentClassNameForEntity.class);

	assertThat(result, notNullValue());
	assertThat(result.editingContext(), is((EOEditingContext) editingContext));
    }

    @Test
    public void createMockInstanceForEntityNamed() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity result = editingContext.createSavedObject(FooEntity.ENTITY_NAME);

	assertThat(result, notNullValue());
	assertThat(result.editingContext(), is((EOEditingContext) editingContext));
    }

    @Test
    public void createMockInstanceForExistingClass() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity result = editingContext.createSavedObject(FooEntity.class);

	assertThat(result, notNullValue());
	assertThat(result.editingContext(), is((EOEditingContext) editingContext));
    }

    @Test
    public void createSavedObjectForFieldAnnotatedAsDummy() throws Throwable {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	StubTestCase stubTestCase = new StubTestCase();

	editingContext.processor = new AnnotationProcessor(stubTestCase);

	editingContext.before();

	EOEnterpriseObject savedObject = stubTestCase.foo();

	assertThat(savedObject, notNullValue());
	assertThat(editingContext.ignoredObjects, hasItem(savedObject));
    }

    @Test
    public void doNotCallObjectWillChangeOnIgnoredObjects() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntityWithRequiredField mockObject = new FooEntityWithRequiredField();

	editingContext.insertSavedObject(mockObject);

	mockObject.setRequired(null);

	editingContext.createSavedObject(FooEntityWithRequiredField.class);

	try {
	    editingContext.saveChanges();
	} catch (Throwable exception) {
	    fail("The mock object required field should be ignored");
	}
    }

    @Test
    public void doNotFetchObjectsFromDatabase() throws Exception {
	EOObjectStoreCoordinator mockCoordinator = mock(EOObjectStoreCoordinator.class);

	MockEditingContext editingContext = new MockEditingContext(mockCoordinator, TEST_MODEL_NAME);

	editingContext.objectsWithFetchSpecification(mockFetchSpecification, editingContext);

	verify(mockCoordinator, never()).objectsWithFetchSpecification(mockFetchSpecification, editingContext);
    }

    @Test
    public void doNotTryToForgetDeletedObjects() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity mockFoo = FooEntity.createFooEntity(editingContext);

	editingContext.deleteObject(mockFoo);

	editingContext = spy(editingContext);

	editingContext.saveChanges();

	verify(editingContext, never()).forgetObject(mockFoo);
    }

    @Test
    public void doNotTryToForgetObjectDeletedByCascade() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity mockFoo = FooEntity.createFooEntity(editingContext);

	FooEntityWithRequiredField mockFoo2 = FooEntityWithRequiredField.createFooEntityWithRequiredField(editingContext, 1);

	mockFoo2.setFooEntityRelationship(mockFoo);

	editingContext.deleteObject(mockFoo2);

	editingContext = spy(editingContext);

	editingContext.saveChanges();

	verify(editingContext, never()).forgetObject(mockFoo);
    }

    @Test
    public void incrementPermanentGlobalIdForEachMockInstance() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	for (int i = 0; i < 10; i++) {
	    FooEntity entity = editingContext.createSavedObject(FooEntity.class);

	    EOKeyGlobalID result = (EOKeyGlobalID) editingContext.globalIDForObject(entity);

	    assertThat((Integer) result.keyValues()[0], is(i + 1));
	}
    }

    @Test
    public void insertMockInstanceCallAwakeFromInsertion() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity mockInstance = spy(new FooEntity());

	editingContext.insertSavedObject(mockInstance);

	verify(mockInstance, times(1)).awakeFromInsertion(editingContext);
    }

    @Test
    @SuppressWarnings("unchecked")
    public void insertMockInstanceForObject() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity mockInstance = new FooEntity();

	editingContext.insertSavedObject(mockInstance);

	NSArray<FooEntity> result = editingContext.registeredObjects();

	assertThat(result, hasItem(mockInstance));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void insertSavedMockMadeWithSubclassMockMaker() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	// What the README tells users to do when a mock has to be registered as saved
	FooEntity mockFoo = mock(FooEntity.class, withSettings().mockMaker(MockMakers.SUBCLASS));

	when(mockFoo.entityName()).thenReturn(FooEntity.ENTITY_NAME);

	editingContext.insertSavedObject(mockFoo);

	NSArray<FooEntity> result = editingContext.registeredObjects();

	assertThat(result, hasItem(mockFoo));
	assertThat(editingContext.globalIDForObject(mockFoo).isTemporary(), is(false));
    }

    @Test
    public void mockEditingContextHasParentMockObjectStoreCoordinator() throws Exception {
	MockEditingContext editingContext = new MockEditingContext();

	assertThat(editingContext.parentObjectStore(), instanceOf(MockObjectStoreCoordinator.class));
    }

    @Test
    public void mockInstanceHasPermanentGlobalId() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity entity = editingContext.createSavedObject(FooEntity.class);

	EOGlobalID result = editingContext.globalIDForObject(entity);

	assertThat(result.isTemporary(), is(false));
    }

    @Test
    public void objectsWithFetchSpecificationDoesNotReturnDeletedObjects() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity mockFoo = FooEntity.createFooEntity(editingContext);

	editingContext.deleteObject(mockFoo);

	@SuppressWarnings("unchecked")
	NSArray<FooEntity> result = editingContext.objectsWithFetchSpecification(mockFetchSpecification);

	assertThat(result.isEmpty(), is(true));
    }

    @Test
    public void objectsWithFetchSpecificationDoesNotReturnMockWithoutEntityName() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	// A mock has no entity name until entityName() is stubbed
	FooEntity mockFoo = mock(FooEntity.class, withSettings().mockMaker(MockMakers.SUBCLASS));

	editingContext.insertObject(mockFoo);

	FooEntity foo = FooEntity.createFooEntity(editingContext);

	@SuppressWarnings("unchecked")
	NSArray<FooEntity> result = editingContext.objectsWithFetchSpecification(mockFetchSpecification);

	assertThat(result.size(), is(1));
	assertThat(result, hasItem(foo));
    }

    @Test
    public void objectsWithFetchSpecificationDoNotReturnSubEntityObjectsIfNotIsDeep() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity.createFooEntity(editingContext);
	SubFooEntity.createSubFooEntity(editingContext);

	when(mockFetchSpecification.isDeep()).thenReturn(false);

	@SuppressWarnings("unchecked")
	NSArray<FooEntity> result = editingContext.objectsWithFetchSpecification(mockFetchSpecification);

	assertThat(result.size(), is(1));
    }

    @Test
    public void objectsWithFetchSpecificationFilterObjectsByEntityName() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity mockFoo = FooEntity.createFooEntity(editingContext);

	DifferentClassNameForEntity.createEntityWithDifferentClassName(editingContext);

	@SuppressWarnings("unchecked")
	NSArray<FooEntity> result = editingContext.objectsWithFetchSpecification(mockFetchSpecification);

	assertThat(result.size(), is(1));
	assertThat(result, hasItem(mockFoo));
    }

    @Test
    public void objectsWithFetchSpecificationFilterObjectsByQualifier() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity mockFoo = FooEntity.createFooEntity(editingContext);

	mockFoo.setBar("wrong");

	mockFoo = FooEntity.createFooEntity(editingContext);

	mockFoo.setBar("correct");

	EOQualifier qualifier = ERXQ.is(FooEntity.BAR_KEY, "correct");

	when(mockFetchSpecification.qualifier()).thenReturn(qualifier);

	@SuppressWarnings("unchecked")
	NSArray<FooEntity> result = editingContext.objectsWithFetchSpecification(mockFetchSpecification);

	assertThat(result.size(), is(1));
	assertThat(result, hasItem(mockFoo));
    }

    @Test
    public void objectsWithFetchSpecificationRespectsFetchLimit() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	for (int i = 0; i < 10; i++) {
	    FooEntity.createFooEntity(editingContext);
	}

	when(mockFetchSpecification.fetchLimit()).thenReturn(5);

	@SuppressWarnings("unchecked")
	NSArray<FooEntity> result = editingContext.objectsWithFetchSpecification(mockFetchSpecification);

	assertThat(result.size(), is(5));
    }

    @Test
    public void objectsWithFetchSpecificationReturnsAllObjectsIfFetchingLimitGreaterThanNumberOfObjects() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity.createFooEntity(editingContext);

	when(mockFetchSpecification.fetchLimit()).thenReturn(2);

	@SuppressWarnings("unchecked")
	NSArray<FooEntity> result = editingContext.objectsWithFetchSpecification(mockFetchSpecification);

	assertThat(result.size(), is(1));
    }

    @Test
    public void objectsWithFetchSpecificationReturnsInsertedObjects() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity mockFoo = FooEntity.createFooEntity(editingContext);

	@SuppressWarnings("unchecked")
	NSArray<FooEntity> result = editingContext.objectsWithFetchSpecification(mockFetchSpecification);

	assertThat(result.size(), is(1));
	assertThat(result, hasItem(mockFoo));
    }

    @Test
    public void objectsWithFetchSpecificationReturnsMockMatchingQualifier() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity wrongFoo = mock(FooEntity.class, withSettings().mockMaker(MockMakers.SUBCLASS));

	when(wrongFoo.entityName()).thenReturn(FooEntity.ENTITY_NAME);
	when(wrongFoo.valueForKeyPath(FooEntity.BAR_KEY)).thenReturn("wrong");

	editingContext.insertSavedObject(wrongFoo);

	FooEntity mockFoo = mock(FooEntity.class, withSettings().mockMaker(MockMakers.SUBCLASS));

	when(mockFoo.entityName()).thenReturn(FooEntity.ENTITY_NAME);

	// What the README tells users to stub, because a qualifier reads the mock through key-value coding
	when(mockFoo.valueForKeyPath(FooEntity.BAR_KEY)).thenReturn("correct");

	editingContext.insertSavedObject(mockFoo);

	EOQualifier qualifier = ERXQ.is(FooEntity.BAR_KEY, "correct");

	when(mockFetchSpecification.qualifier()).thenReturn(qualifier);

	@SuppressWarnings("unchecked")
	NSArray<FooEntity> result = editingContext.objectsWithFetchSpecification(mockFetchSpecification);

	assertThat(result.size(), is(1));
	assertThat(result, hasItem(mockFoo));
    }

    @Test
    public void objectsWithFetchSpecificationReturnsMockObjects() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity mockFoo = editingContext.createSavedObject(FooEntity.class);

	@SuppressWarnings("unchecked")
	NSArray<FooEntity> result = editingContext.objectsWithFetchSpecification(mockFetchSpecification);

	assertThat(result.size(), is(1));
	assertThat(result, hasItem(mockFoo));
    }

    @Test
    public void objectsWithFetchSpecificationReturnsMockRegisteredAsSaved() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	// The README tells users that a mock registered this way comes back from a fetch
	FooEntity mockFoo = mock(FooEntity.class, withSettings().mockMaker(MockMakers.SUBCLASS));

	when(mockFoo.entityName()).thenReturn(FooEntity.ENTITY_NAME);

	editingContext.insertSavedObject(mockFoo);

	@SuppressWarnings("unchecked")
	NSArray<FooEntity> result = editingContext.objectsWithFetchSpecification(mockFetchSpecification);

	assertThat(result.size(), is(1));
	assertThat(result, hasItem(mockFoo));
    }

    @Test
    public void objectsWithFetchSpecificationReturnSubEntityObjectsIfIsDeep() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity.createFooEntity(editingContext);
	SubFooEntity.createSubFooEntity(editingContext);

	when(mockFetchSpecification.isDeep()).thenReturn(true);

	@SuppressWarnings("unchecked")
	NSArray<FooEntity> result = editingContext.objectsWithFetchSpecification(mockFetchSpecification);

	assertThat(result.size(), is(2));
    }

    @Test
    public void objectsWithFetchSpecificationSortObjectsBySortingOrder() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	for (int i = 9; i > 0; i--) {
	    FooEntity mockFoo = FooEntity.createFooEntity(editingContext);

	    mockFoo.setBar(Integer.toString(i));
	}

	when(mockFetchSpecification.sortOrderings()).thenReturn(ERXS.ascs(FooEntity.BAR_KEY));

	@SuppressWarnings("unchecked")
	NSArray<FooEntity> result = editingContext.objectsWithFetchSpecification(mockFetchSpecification);

	for (int i = 0; i < 9; i++) {
	    FooEntity foo = result.get(i);

	    assertThat(foo.bar(), is(Integer.toString(i + 1)));
	}
    }

    @Test
    public void recordMockInstanceForFutureFetching() throws Exception {
	MockEditingContext editingContext = new MockEditingContext(TEST_MODEL_NAME);

	FooEntity mockEntity = editingContext.createSavedObject(FooEntity.class);

	EOFetchSpecification fetchSpecification = new EOFetchSpecification(FooEntity.ENTITY_NAME, null, null);

	@SuppressWarnings("unchecked")
	NSArray<FooEntity> result = editingContext.objectsWithFetchSpecification(fetchSpecification);

	assertThat(result.size(), is(1));
	assertThat(result.get(0), is(mockEntity));
    }

    @Test
    public void removeModelsLoadedAfterTestExecution() throws Throwable {
	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	editingContext.before();
	editingContext.after();

	assertThat(EOModelGroup.defaultGroup().modelNamed(TEST_MODEL_NAME), nullValue());
    }

    @Test
    public void saveChangesLeavesMockRegisteredAsSavedAlone() throws Exception {
	MockEditingContext editingContext = (MockEditingContext) initEditingContext(TEST_MODEL_NAME);

	editingContext.before();

	// The README tells users that a mock registered as saved needs only its entity name
	FooEntity mockFoo = mock(FooEntity.class, withSettings().mockMaker(MockMakers.SUBCLASS));

	when(mockFoo.entityName()).thenReturn(FooEntity.ENTITY_NAME);

	editingContext.insertSavedObject(mockFoo);

	FooEntityWithRequiredField foo = FooEntityWithRequiredField.createFooEntityWithRequiredField(editingContext, 1);

	foo.setFooEntityRelationship(mockFoo);

	editingContext.saveChanges();

	assertThat(editingContext.globalIDForObject(foo).isTemporary(), is(false));

	editingContext.after();
    }

    @Test
    public void savedObjectHasNonTemporaryGlobalId() throws Exception {
	AbstractEditingContextRule editingContext = initEditingContext(TEST_MODEL_NAME);

	editingContext.before();

	FooEntity mockFoo = FooEntity.createFooEntity(editingContext);

	editingContext.saveChanges();

	assertThat(mockFoo.__globalID().isTemporary(), is(false));

	editingContext.after();
    }

    @Test
    public void savedObjectIncrementsGlobalFakeId() throws Exception {
	MockEditingContext editingContext = (MockEditingContext) initEditingContext(TEST_MODEL_NAME);

	editingContext.before();

	editingContext.createSavedObject(FooEntity.class);

	FooEntity mockFoo = FooEntity.createFooEntity(editingContext);

	editingContext.saveChanges();

	assertThat((Integer) ((EOKeyGlobalID) mockFoo.__globalID()).keyValues()[0], is(2));

	editingContext.after();
    }

    @Test
    public void savedObjectUsesGlobalFakeId() throws Exception {
	MockEditingContext editingContext = (MockEditingContext) initEditingContext(TEST_MODEL_NAME);

	editingContext.before();

	FooEntity.createFooEntity(editingContext);

	editingContext.saveChanges();

	FooEntity mockFoo = editingContext.createSavedObject(FooEntity.class);

	assertThat((Integer) ((EOKeyGlobalID) mockFoo.__globalID()).keyValues()[0], is(2));

	editingContext.after();
    }

    @Test
    public void savedObjectUsesGlobalFakeIdInCaseOfALongPK() throws Exception {
	MockEditingContext editingContext = (MockEditingContext) initEditingContext(TEST_MODEL_NAME);

	editingContext.before();

	LongPKEntity.createLongPKEntity(editingContext);

	editingContext.saveChanges();

	LongPKEntity mockLongPKEntity = editingContext.createSavedObject(LongPKEntity.class);

	assertThat(primaryKeyObjectForObject(mockLongPKEntity), instanceOf(Long.class));
	assertThat(primaryKeyObjectForObject(mockLongPKEntity), is((Object) 2L));

	editingContext.after();
    }

    @BeforeEach
    public void setup() {
	lenient().when(mockFetchSpecification.entityName()).thenReturn(FooEntity.ENTITY_NAME);
    }
}
