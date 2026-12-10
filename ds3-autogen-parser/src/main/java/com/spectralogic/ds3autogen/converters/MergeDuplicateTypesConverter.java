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
import com.google.common.collect.ImmutableSet;
import com.spectralogic.ds3autogen.api.models.apispec.*;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import static com.spectralogic.ds3autogen.utils.ConverterUtil.isEmpty;

/**
 * Some BP request handlers can return either an old (subset) response struct
 * or a new (superset) response struct that contains all the same fields plus
 * additional information. Because the generators enforce a single response
 * model per request handler, this converter massages the contract so that
 * only the new superset type's content remains, renamed to a backwards
 * compatible type name. This also removes the now obsolete subset type from
 * the type map and de-duplicates the resulting response types.
 *
 * This is a hard coded, explicit mapping of known subset/superset type pairs.
 * If additional contract changes of this nature are introduced in the future,
 * they should be reviewed and added to {@link #TYPE_RENAME_MAP} and
 * {@link #TYPES_TO_REMOVE} intentionally.
 */
public final class MergeDuplicateTypesConverter {

    private MergeDuplicateTypesConverter() { }

    /**
     * Maps both the subset and superset type names to the resulting type
     * name that all references should be rewritten to. The superset type's
     * content (its Ds3Type) is kept and renamed to this resulting name,
     * while the subset type's content is discarded (see {@link #TYPES_TO_REMOVE}).
     */
    protected static final ImmutableMap<String, String> TYPE_RENAME_MAP = ImmutableMap.<String, String>builder()
            .put("com.spectralogic.s3.common.dao.domain.ds3.S3Object",
                    "com.spectralogic.s3.server.handler.reqhandler.spectrads3.object.S3Object")
            .put("com.spectralogic.s3.server.handler.reqhandler.spectrads3.object.BaseGetObjectsRequestHandler$S3ObjectWithSize",
                    "com.spectralogic.s3.server.handler.reqhandler.spectrads3.object.S3Object")

            .put("com.spectralogic.s3.common.dao.domain.tape.TapeLibrary",
                    "com.spectralogic.s3.server.domain.TapeLibrary")
            .put("com.spectralogic.s3.server.domain.DetailedTapeLibrary",
                    "com.spectralogic.s3.server.domain.TapeLibrary")

            //DetailedTape and NamedDetailedTape are identical supersets of the old Tape type.
            //DetailedTape's content is kept (see TYPES_TO_REMOVE) and renamed back to Tape's old name.
            .put("com.spectralogic.s3.common.dao.domain.tape.DetailedTape",
                    "com.spectralogic.s3.common.dao.domain.tape.Tape")
            .put("com.spectralogic.s3.server.handler.reqhandler.spectrads3.tape.GetTapesRequestHandler$NamedDetailedTape",
                    "com.spectralogic.s3.common.dao.domain.tape.Tape")
            .build();

    /**
     * The subset type names whose Ds3Type content should be removed entirely
     * from the type map, since the superset type's content will be used
     * instead (renamed to the resulting type name).
     */
    protected static final ImmutableSet<String> TYPES_TO_REMOVE = ImmutableSet.of(
            "com.spectralogic.s3.common.dao.domain.ds3.S3Object",
            "com.spectralogic.s3.common.dao.domain.tape.TapeLibrary",
            //Old subset Tape type: its content is discarded in favor of DetailedTape's superset content.
            "com.spectralogic.s3.common.dao.domain.tape.Tape",
            //Duplicate superset of DetailedTape: only DetailedTape's content is kept (renamed to Tape).
            "com.spectralogic.s3.server.handler.reqhandler.spectrads3.tape.GetTapesRequestHandler$NamedDetailedTape");

    /**
     * Merges known subset/superset type pairs within the Ds3ApiSpec, renaming
     * all references to the resulting type name, removing the subset type's
     * content, and de-duplicating any resulting response types.
     */
    public static Ds3ApiSpec mergeDuplicateTypes(final Ds3ApiSpec spec) {
        return new Ds3ApiSpec(
                mergeTypesInRequests(spec.getRequests()),
                mergeTypesInTypeMap(spec.getTypes()));
    }

    /**
     * Renames a type name if it is a known subset or superset type within
     * {@link #TYPE_RENAME_MAP}, otherwise returns the type name unchanged.
     */
    protected static String renameType(final String typeName) {
        if (isEmpty(typeName)) {
            return typeName;
        }
        return TYPE_RENAME_MAP.getOrDefault(typeName, typeName);
    }

    /**
     * Removes the subset types from the type map, and renames all remaining
     * references to the subset/superset types (both the type map key and the
     * contents of the Ds3Type) to the resulting type name.
     */
    protected static ImmutableMap<String, Ds3Type> mergeTypesInTypeMap(
            final ImmutableMap<String, Ds3Type> types) {
        if (isEmpty(types)) {
            return ImmutableMap.of();
        }
        final ImmutableMap.Builder<String, Ds3Type> builder = ImmutableMap.builder();
        for (final Map.Entry<String, Ds3Type> entry : types.entrySet()) {
            if (TYPES_TO_REMOVE.contains(entry.getKey())) {
                continue; //Removes the obsolete subset type from the type map
            }
            builder.put(renameType(entry.getKey()), renameDs3Type(entry.getValue()));
        }
        return builder.build();
    }

    /**
     * Renames the Ds3Type's name and all its elements' types/component types
     * if they reference a known subset or superset type.
     */
    protected static Ds3Type renameDs3Type(final Ds3Type type) {
        return new Ds3Type(
                renameType(type.getName()),
                type.getNameToMarshal(),
                renameAllElements(type.getElements()),
                type.getEnumConstants());
    }

    /**
     * Renames the type and component type of all Ds3Elements within the list
     * if they reference a known subset or superset type.
     */
    protected static ImmutableList<Ds3Element> renameAllElements(
            final ImmutableList<Ds3Element> elements) {
        if (isEmpty(elements)) {
            return ImmutableList.of();
        }
        final ImmutableList.Builder<Ds3Element> builder = ImmutableList.builder();
        for (final Ds3Element element : elements) {
            builder.add(new Ds3Element(
                    element.getName(),
                    renameType(element.getType()),
                    renameType(element.getComponentType()),
                    element.getDs3Annotations(),
                    element.getNullable()));
        }
        return builder.build();
    }

    /**
     * Renames all response types within all requests that reference a known
     * subset or superset type, and de-duplicates response types within each
     * response code that now reference the same type as a result of the
     * renaming.
     */
    protected static ImmutableList<Ds3Request> mergeTypesInRequests(
            final ImmutableList<Ds3Request> requests) {
        if (isEmpty(requests)) {
            return ImmutableList.of();
        }
        final ImmutableList.Builder<Ds3Request> builder = ImmutableList.builder();
        for (final Ds3Request request : requests) {
            builder.add(mergeTypesInRequest(request));
        }
        return builder.build();
    }

    /**
     * Renames and de-duplicates the response types of a single Ds3Request.
     */
    protected static Ds3Request mergeTypesInRequest(final Ds3Request request) {
        return new Ds3Request(
                request.getName(),
                request.getHttpVerb(),
                request.getClassification(),
                request.getBucketRequirement(),
                request.getObjectRequirement(),
                request.getAction(),
                request.getResource(),
                request.getResourceType(),
                request.getOperation(),
                request.getIncludeInPath(),
                mergeTypesInAllResponseCodes(request.getDs3ResponseCodes()),
                request.getOptionalQueryParams(),
                request.getRequiredQueryParams());
    }

    /**
     * Renames and de-duplicates the response types of all Ds3ResponseCodes
     * within the list.
     */
    protected static ImmutableList<Ds3ResponseCode> mergeTypesInAllResponseCodes(
            final ImmutableList<Ds3ResponseCode> responseCodes) {
        if (isEmpty(responseCodes)) {
            return ImmutableList.of();
        }
        final ImmutableList.Builder<Ds3ResponseCode> builder = ImmutableList.builder();
        for (final Ds3ResponseCode responseCode : responseCodes) {
            builder.add(mergeTypesInResponseCode(responseCode));
        }
        return builder.build();
    }

    /**
     * Renames the response types within a Ds3ResponseCode, and removes any
     * duplicate response types that result from the renaming.
     */
    protected static Ds3ResponseCode mergeTypesInResponseCode(final Ds3ResponseCode responseCode) {
        return new Ds3ResponseCode(
                responseCode.getCode(),
                dedupeResponseTypes(renameAllResponseTypes(responseCode.getDs3ResponseTypes())));
    }

    /**
     * Renames the type and component type of all Ds3ResponseTypes within the
     * list if they reference a known subset or superset type.
     */
    protected static ImmutableList<Ds3ResponseType> renameAllResponseTypes(
            final ImmutableList<Ds3ResponseType> responseTypes) {
        if (isEmpty(responseTypes)) {
            return ImmutableList.of();
        }
        final ImmutableList.Builder<Ds3ResponseType> builder = ImmutableList.builder();
        for (final Ds3ResponseType responseType : responseTypes) {
            builder.add(new Ds3ResponseType(
                    renameType(responseType.getType()),
                    renameType(responseType.getComponentType()),
                    responseType.getOriginalTypeName()));
        }
        return builder.build();
    }

    /**
     * Removes duplicate Ds3ResponseTypes from the list, where a duplicate is
     * defined as having the same type and component type as a previously
     * encountered entry. The original order of entries is preserved.
     */
    protected static ImmutableList<Ds3ResponseType> dedupeResponseTypes(
            final ImmutableList<Ds3ResponseType> responseTypes) {
        if (isEmpty(responseTypes)) {
            return ImmutableList.of();
        }
        final Set<String> seen = new LinkedHashSet<>();
        final ImmutableList.Builder<Ds3ResponseType> builder = ImmutableList.builder();
        for (final Ds3ResponseType responseType : responseTypes) {
            final String key = responseType.getType() + "|" + responseType.getComponentType();
            if (seen.add(key)) {
                builder.add(responseType);
            }
        }
        return builder.build();
    }
}
