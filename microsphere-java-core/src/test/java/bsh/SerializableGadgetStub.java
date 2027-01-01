/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package bsh;

import java.io.Serializable;

/**
 * A harmless test stub placed in the {@code bsh} package solely to exercise the default
 * deserialization gadget deny-list (the {@code bsh.} prefix) in {@code ObjectInputFilterUtils}.
 * It carries no behavior and is never used outside tests.
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 */
public class SerializableGadgetStub implements Serializable {

    private static final long serialVersionUID = 1L;

    private String value = "stub";

    public String getValue() {
        return value;
    }
}
