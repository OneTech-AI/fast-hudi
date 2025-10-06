/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package org.apache.hudi.common.table.read;

import org.apache.hudi.common.util.Option;

import java.io.Serializable;
import java.util.Map;
import java.util.Objects;

/**
 * A POJO representing a buffered record in FileGroupRecordBuffer.
 * This replaces the usage of Pair&lt;Option&lt;T&gt;, Map&lt;String, Object&gt;&gt; to provide
 * better type safety, memory efficiency, and clearer semantics.
 *
 * @param <T> The type of engine-specific record representation
 */
public class BufferedRecord<T> implements Serializable {

  private static final long serialVersionUID = 1L;

  private final Option<T> recordData;
  private final Map<String, Object> metadata;
  private final Comparable cachedOrderingValue;

  public BufferedRecord(Option<T> recordData, Map<String, Object> metadata, Comparable cachedOrderingValue) {
    this.recordData = recordData;
    this.metadata = metadata;
    this.cachedOrderingValue = cachedOrderingValue;
  }

  public BufferedRecord(Option<T> recordData, Map<String, Object> metadata) {
    this.recordData = recordData;
    this.metadata = metadata;
    this.cachedOrderingValue = null;
  }

  public Option<T> getRecordData() {
    return recordData;
  }

  public Map<String, Object> getMetadata() {
    return metadata;
  }

  public Comparable getCachedOrderingValue() {
    return cachedOrderingValue;
  }

  public boolean hasCachedOrderingValue() {
    return cachedOrderingValue != null;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    BufferedRecord<?> that = (BufferedRecord<?>) o;
    return Objects.equals(recordData, that.recordData) 
        && Objects.equals(metadata, that.metadata) 
        && Objects.equals(cachedOrderingValue, that.cachedOrderingValue);
  }

  @Override
  public int hashCode() {
    return Objects.hash(recordData, metadata, cachedOrderingValue);
  }

  @Override
  public String toString() {
    return "BufferedRecord{" +
        "recordData=" + recordData +
        ", metadata=" + metadata +
        ", cachedOrderingValue=" + cachedOrderingValue +
        '}';
  }
}