/*
 * ******************************************************************************
 *   Copyright 2014-2017 Spectra Logic Corporation. All Rights Reserved.
 *   Licensed under the Apache License, Version 2.0 (the "License"). You may not use
 *   this file except in compliance with the License. A copy of the License is located at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 *   or in the "license" file accompanying this file.
 *   This file is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR
 *   CONDITIONS OF ANY KIND, either express or implied. See the License for the
 *   specific language governing permissions and limitations under the License.
 * ****************************************************************************
 */

package com.spectralogic.ds3autogen.converters;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.spectralogic.ds3autogen.api.models.apispec.*;
import com.spectralogic.ds3autogen.api.models.enums.*;
import org.junit.Test;

import static com.spectralogic.ds3autogen.converters.MergeDuplicateTypesConverter.*;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;

public class MergeDuplicateTypesConverter_Test {

    private static final String SUBSET_TYPE = "com.spectralogic.s3.common.dao.domain.ds3.S3Object";
    private static final String SUPERSET_TYPE = "com.spectralogic.s3.server.handler.reqhandler.spectrads3.object.BaseGetObjectsRequestHandler$S3ObjectWithSize";
    private static final String TARGET_TYPE = "com.spectralogic.s3.server.handler.reqhandler.spectrads3.object.S3Object";

    private static final String OLD_TAPE_TYPE = "com.spectralogic.s3.common.dao.domain.tape.Tape";
    private static final String DETAILED_TAPE_TYPE = "com.spectralogic.s3.common.dao.domain.tape.DetailedTape";
    private static final String NAMED_DETAILED_TAPE_TYPE = "com.spectralogic.s3.server.handler.reqhandler.spectrads3.tape.GetTapesRequestHandler$NamedDetailedTape";

    @Test
    public void renameType_UnknownType_Test() {
        assertThat(renameType(null), is((String) null));
        assertThat(renameType(""), is(""));
        assertThat(renameType("com.test.package.SimpleType"), is("com.test.package.SimpleType"));
    }

    @Test
    public void renameType_KnownSubsetAndSupersetTypes_Test() {
        assertThat(renameType(SUBSET_TYPE), is(TARGET_TYPE));
        assertThat(renameType(SUPERSET_TYPE), is(TARGET_TYPE));

        assertThat(
                renameType("com.spectralogic.s3.common.dao.domain.tape.TapeLibrary"),
                is("com.spectralogic.s3.server.domain.TapeLibrary"));
        assertThat(
                renameType("com.spectralogic.s3.server.domain.DetailedTapeLibrary"),
                is("com.spectralogic.s3.server.domain.TapeLibrary"));

        assertThat(renameType(DETAILED_TAPE_TYPE), is(OLD_TAPE_TYPE));
        assertThat(renameType(NAMED_DETAILED_TAPE_TYPE), is(OLD_TAPE_TYPE));
    }

    @Test
    public void mergeTypesInTypeMap_TapePair_RemovesOldSubsetAndDuplicateSuperset_RenamesDetailedTape_Test() {
        final Ds3Type oldTapeType = new Ds3Type(
                OLD_TAPE_TYPE,
                ImmutableList.of(new Ds3Element("BarCode", "java.lang.String", null, false)));

        final Ds3Type detailedTapeType = new Ds3Type(
                DETAILED_TAPE_TYPE,
                ImmutableList.of(
                        new Ds3Element("BarCode", "java.lang.String", null, false),
                        new Ds3Element("DriveId", "java.util.UUID", null, false)));

        final Ds3Type namedDetailedTapeType = new Ds3Type(
                NAMED_DETAILED_TAPE_TYPE,
                ImmutableList.of(
                        new Ds3Element("BarCode", "java.lang.String", null, false),
                        new Ds3Element("DriveId", "java.util.UUID", null, false)));

        final ImmutableMap<String, Ds3Type> typeMap = ImmutableMap.of(
                OLD_TAPE_TYPE, oldTapeType,
                DETAILED_TAPE_TYPE, detailedTapeType,
                NAMED_DETAILED_TAPE_TYPE, namedDetailedTapeType);

        final ImmutableMap<String, Ds3Type> result = mergeTypesInTypeMap(typeMap);

        assertThat(result.size(), is(1));
        assertTrue(result.containsKey(OLD_TAPE_TYPE));
        assertFalse(result.containsKey(DETAILED_TAPE_TYPE));
        assertFalse(result.containsKey(NAMED_DETAILED_TAPE_TYPE));

        final Ds3Type mergedType = result.get(OLD_TAPE_TYPE);
        assertThat(mergedType.getName(), is(OLD_TAPE_TYPE));
        assertThat(mergedType.getElements().size(), is(2));
    }

    @Test
    public void mergeTypesInTypeMap_RemovesSubsetAndRenamesSuperset_Test() {
        final Ds3Type subsetType = new Ds3Type(
                SUBSET_TYPE,
                ImmutableList.of(new Ds3Element("Name", "java.lang.String", null, false)));

        final Ds3Type supersetType = new Ds3Type(
                SUPERSET_TYPE,
                ImmutableList.of(
                        new Ds3Element("Name", "java.lang.String", null, false),
                        new Ds3Element("Size", "long", null, false)));

        final ImmutableMap<String, Ds3Type> typeMap = ImmutableMap.of(
                SUBSET_TYPE, subsetType,
                SUPERSET_TYPE, supersetType);

        final ImmutableMap<String, Ds3Type> result = mergeTypesInTypeMap(typeMap);

        assertThat(result.size(), is(1));
        assertFalse(result.containsKey(SUBSET_TYPE));
        assertFalse(result.containsKey(SUPERSET_TYPE));
        assertTrue(result.containsKey(TARGET_TYPE));

        final Ds3Type mergedType = result.get(TARGET_TYPE);
        assertThat(mergedType.getName(), is(TARGET_TYPE));
        assertThat(mergedType.getElements().size(), is(2));
    }

    @Test
    public void mergeTypesInTypeMap_RewritesElementTypeReferences_Test() {
        final Ds3Type unrelatedType = new Ds3Type(
                "com.test.package.Container",
                ImmutableList.of(new Ds3Element("Objects", "array", SUPERSET_TYPE, false)));

        final ImmutableMap<String, Ds3Type> typeMap = ImmutableMap.of(unrelatedType.getName(), unrelatedType);
        final ImmutableMap<String, Ds3Type> result = mergeTypesInTypeMap(typeMap);

        assertThat(result.size(), is(1));
        final Ds3Type resultType = result.get(unrelatedType.getName());
        assertThat(resultType.getElements().get(0).getComponentType(), is(TARGET_TYPE));
    }

    @Test
    public void dedupeResponseTypes_Test() {
        final ImmutableList<Ds3ResponseType> responseTypes = ImmutableList.of(
                new Ds3ResponseType("array", SUBSET_TYPE),
                new Ds3ResponseType("array", SUPERSET_TYPE));

        final ImmutableList<Ds3ResponseType> result = dedupeResponseTypes(
                renameAllResponseTypes(responseTypes));

        assertThat(result.size(), is(1));
        assertThat(result.get(0).getComponentType(), is(TARGET_TYPE));
    }

    @Test
    public void dedupeResponseTypes_NoComponentType_Test() {
        //Mirrors the GetTapeLibraryRequestHandler case, where no ComponentType is used
        final ImmutableList<Ds3ResponseType> responseTypes = ImmutableList.of(
                new Ds3ResponseType("com.spectralogic.s3.common.dao.domain.tape.TapeLibrary", null),
                new Ds3ResponseType("com.spectralogic.s3.server.domain.DetailedTapeLibrary", null));

        final ImmutableList<Ds3ResponseType> result = dedupeResponseTypes(
                renameAllResponseTypes(responseTypes));

        assertThat(result.size(), is(1));
        assertThat(result.get(0).getType(), is("com.spectralogic.s3.server.domain.TapeLibrary"));
    }

    @Test
    public void mergeTypesInRequest_DedupesResponseCode_Test() {
        final Ds3Request request = new Ds3Request(
                "com.spectralogic.s3.server.handler.reqhandler.spectrads3.object.GetObjectsRequestHandler",
                HttpVerb.GET,
                Classification.spectrads3,
                null,
                null,
                Action.LIST,
                Resource.OBJECT,
                ResourceType.NON_SINGLETON,
                null,
                false,
                ImmutableList.of(
                        new Ds3ResponseCode(200, ImmutableList.of(
                                new Ds3ResponseType("array", SUBSET_TYPE),
                                new Ds3ResponseType("array", SUPERSET_TYPE)))),
                null,
                null);

        final Ds3Request result = mergeTypesInRequest(request);

        assertThat(result.getDs3ResponseCodes().size(), is(1));
        final Ds3ResponseCode responseCode = result.getDs3ResponseCodes().get(0);
        assertThat(responseCode.getDs3ResponseTypes().size(), is(1));
        assertThat(responseCode.getDs3ResponseTypes().get(0).getComponentType(), is(TARGET_TYPE));
    }

    @Test
    public void mergeTypesInRequest_TapePair_RenamesSingleResponseType_Test() {
        //Mirrors GetTapeRequestHandler: a single response type (no duplicate), just needs renaming
        final Ds3Request request = new Ds3Request(
                "com.spectralogic.s3.server.handler.reqhandler.spectrads3.tape.GetTapeRequestHandler",
                HttpVerb.GET,
                Classification.spectrads3,
                null,
                null,
                Action.SHOW,
                Resource.TAPE,
                ResourceType.SINGLETON,
                null,
                false,
                ImmutableList.of(
                        new Ds3ResponseCode(200, ImmutableList.of(
                                new Ds3ResponseType(DETAILED_TAPE_TYPE, null)))),
                null,
                null);

        final Ds3Request result = mergeTypesInRequest(request);

        assertThat(result.getDs3ResponseCodes().size(), is(1));
        final Ds3ResponseCode responseCode = result.getDs3ResponseCodes().get(0);
        assertThat(responseCode.getDs3ResponseTypes().size(), is(1));
        assertThat(responseCode.getDs3ResponseTypes().get(0).getType(), is(OLD_TAPE_TYPE));
    }

    @Test
    public void mergeTypesInRequest_TapesPair_RenamesArrayResponseType_Test() {
        //Mirrors GetTapesRequestHandler: a single array response type referencing NamedDetailedTape
        final Ds3Request request = new Ds3Request(
                "com.spectralogic.s3.server.handler.reqhandler.spectrads3.tape.GetTapesRequestHandler",
                HttpVerb.GET,
                Classification.spectrads3,
                null,
                null,
                Action.LIST,
                Resource.TAPE,
                ResourceType.NON_SINGLETON,
                null,
                false,
                ImmutableList.of(
                        new Ds3ResponseCode(200, ImmutableList.of(
                                new Ds3ResponseType("array", NAMED_DETAILED_TAPE_TYPE)))),
                null,
                null);

        final Ds3Request result = mergeTypesInRequest(request);

        assertThat(result.getDs3ResponseCodes().size(), is(1));
        final Ds3ResponseCode responseCode = result.getDs3ResponseCodes().get(0);
        assertThat(responseCode.getDs3ResponseTypes().size(), is(1));
        assertThat(responseCode.getDs3ResponseTypes().get(0).getComponentType(), is(OLD_TAPE_TYPE));
    }

    @Test
    public void mergeDuplicateTypes_FullSpec_Test() {
        final Ds3Type subsetType = new Ds3Type(
                SUBSET_TYPE,
                ImmutableList.of(new Ds3Element("Name", "java.lang.String", null, false)));

        final Ds3Type supersetType = new Ds3Type(
                SUPERSET_TYPE,
                ImmutableList.of(
                        new Ds3Element("Name", "java.lang.String", null, false),
                        new Ds3Element("Size", "long", null, false)));

        final Ds3Request request = new Ds3Request(
                "com.spectralogic.s3.server.handler.reqhandler.spectrads3.object.GetObjectsRequestHandler",
                HttpVerb.GET,
                Classification.spectrads3,
                null,
                null,
                Action.LIST,
                Resource.OBJECT,
                ResourceType.NON_SINGLETON,
                null,
                false,
                ImmutableList.of(
                        new Ds3ResponseCode(200, ImmutableList.of(
                                new Ds3ResponseType("array", SUBSET_TYPE),
                                new Ds3ResponseType("array", SUPERSET_TYPE)))),
                null,
                null);

        final Ds3ApiSpec spec = new Ds3ApiSpec(
                ImmutableList.of(request),
                ImmutableMap.of(
                        SUBSET_TYPE, subsetType,
                        SUPERSET_TYPE, supersetType));

        final Ds3ApiSpec result = mergeDuplicateTypes(spec);

        //Type map should only contain the merged type, under the resulting target name
        assertThat(result.getTypes().size(), is(1));
        assertTrue(result.getTypes().containsKey(TARGET_TYPE));
        assertThat(result.getTypes().get(TARGET_TYPE).getElements().size(), is(2));

        //Response code should have a single, de-duplicated response type
        final Ds3ResponseCode responseCode = result.getRequests().get(0).getDs3ResponseCodes().get(0);
        assertThat(responseCode.getDs3ResponseTypes().size(), is(1));
        assertThat(responseCode.getDs3ResponseTypes().get(0).getComponentType(), is(TARGET_TYPE));
    }
}
