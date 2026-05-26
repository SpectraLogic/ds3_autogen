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

package com.spectralogic.ds3autogen.go.generators.client.command;

import com.spectralogic.ds3autogen.api.models.apispec.Ds3Request;
import com.spectralogic.ds3autogen.go.models.client.Command;
import org.junit.Test;

import static com.spectralogic.ds3autogen.testutil.Ds3ModelFixtures.getCompleteBlobRequest;
import static com.spectralogic.ds3autogen.testutil.Ds3ModelFixtures.getRequestAmazonS3GetObject;
import static org.assertj.core.api.Assertions.assertThat;

public class GetObjectCommandGenerator_Test {

    private final GetObjectCommandGenerator generator = new GetObjectCommandGenerator();

    @Test
    public void includeLogger_GetObject_Test() {
        final Ds3Request request = getRequestAmazonS3GetObject();
        final Command command = generator.generate(request);
        assertThat(command.getIncludeLogger()).isFalse();
    }

    @Test
    public void includeLogger_CompleteBlob_Test() {
        final Ds3Request request = getCompleteBlobRequest();
        final Command command = generator.generate(request);
        assertThat(command.getIncludeLogger()).isTrue();
    }
}
