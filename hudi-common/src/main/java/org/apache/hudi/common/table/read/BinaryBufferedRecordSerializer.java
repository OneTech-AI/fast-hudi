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

import org.apache.hudi.common.engine.HoodieReaderContext;
import org.apache.hudi.common.util.Option;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.Serializable;
import java.util.Map;

/**
 * Binary serializer for BufferedRecord that converts records to compact binary format
 * to reduce memory footprint in ExternalSpillableMap.
 *
 * @param <T> The type of engine-specific record representation
 */
public class BinaryBufferedRecordSerializer<T> implements Serializable {

  private static final long serialVersionUID = 1L;

  private final HoodieReaderContext<T> readerContext;

  public BinaryBufferedRecordSerializer(HoodieReaderContext<T> readerContext) {
    this.readerContext = readerContext;
  }

  /**
   * Serializes a BufferedRecord to byte array for compact storage.
   *
   * @param bufferedRecord The record to serialize
   * @return Byte array representation
   * @throws IOException If serialization fails
   */
  public byte[] serialize(BufferedRecord<T> bufferedRecord) throws IOException {
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    Output output = new Output(baos);
    Kryo kryo = new Kryo();
    
    try {
      kryo.writeObject(output, bufferedRecord.getRecordData());
      kryo.writeObject(output, bufferedRecord.getMetadata());
      kryo.writeObjectOrNull(output, bufferedRecord.getCachedOrderingValue(), Comparable.class);
      output.flush();
      return baos.toByteArray();
    } finally {
      output.close();
    }
  }

  /**
   * Deserializes byte array back to BufferedRecord.
   *
   * @param bytes The byte array to deserialize
   * @return Reconstructed BufferedRecord
   * @throws IOException If deserialization fails
   */
  @SuppressWarnings("unchecked")
  public BufferedRecord<T> deserialize(byte[] bytes) throws IOException {
    ByteArrayInputStream bais = new ByteArrayInputStream(bytes);
    Input input = new Input(bais);
    Kryo kryo = new Kryo();
    
    try {
      Option<T> recordData = (Option<T>) kryo.readObject(input, Option.class);
      Map<String, Object> metadata = (Map<String, Object>) kryo.readObject(input, Map.class);
      Comparable cachedOrderingValue = kryo.readObjectOrNull(input, Comparable.class);
      
      return new BufferedRecord<>(recordData, metadata, cachedOrderingValue);
    } finally {
      input.close();
    }
  }

  /**
   * Creates a BinaryBufferedRecord wrapper that holds serialized data.
   *
   * @param bufferedRecord The record to wrap
   * @return Binary wrapper
   * @throws IOException If serialization fails
   */
  public BinaryBufferedRecord createBinary(BufferedRecord<T> bufferedRecord) throws IOException {
    return new BinaryBufferedRecord(serialize(bufferedRecord));
  }

  /**
   * Binary wrapper class that holds serialized BufferedRecord data.
   */
  public static class BinaryBufferedRecord implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private final byte[] serializedData;

    public BinaryBufferedRecord(byte[] serializedData) {
      this.serializedData = serializedData;
    }

    public byte[] getSerializedData() {
      return serializedData;
    }
  }
}