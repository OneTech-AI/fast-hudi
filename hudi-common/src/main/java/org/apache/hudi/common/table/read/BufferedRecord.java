/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.hudi.common.table.read;

import org.apache.hudi.common.util.Option;
import org.apache.hudi.common.serialization.SerializationUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;

/**
 * A POJO to store a buffered record along with its metadata.
 * This class is designed to be more space-efficient than using Pair&lt;Option&lt;T&gt;, Map&lt;String, Object&gt;&gt;
 * for record buffer in file group reader.
 * 
 * @param <T> The type of the record
 */
public class BufferedRecord<T> implements Serializable {
  
  private static final long serialVersionUID = 1L;
  
  /**
   * The record data, can be null for delete records
   */
  private transient Option<T> recordOption;
  
  /**
   * The record metadata
   */
  private transient Map<String, Object> metadata;
  
  /**
   * Cached ordering value for the record
   */
  private Comparable<?> orderingValue;
  
  /**
   * Binary representation of the record data and metadata for more efficient storage
   * This is used when spilling to disk to save space
   */
  private byte[] serializedData;
  
  /**
   * Flag to indicate if the record has been serialized to binary format
   */
  private boolean isSerialized;
  
  /**
   * Create a new BufferedRecord with the given record data and metadata
   * 
   * @param recordOption The record data (can be empty for delete records)
   * @param metadata The record metadata
   * @param orderingValue The cached ordering value for the record
   */
  public BufferedRecord(Option<T> recordOption, Map<String, Object> metadata, Comparable<?> orderingValue) {
    this.recordOption = recordOption;
    this.metadata = metadata;
    this.orderingValue = orderingValue;
    this.isSerialized = false;
    this.serializedData = null;
  }
  
  /**
   * Create a new BufferedRecord with the given record data and metadata
   * 
   * @param recordOption The record data (can be empty for delete records)
   * @param metadata The record metadata
   */
  public BufferedRecord(Option<T> recordOption, Map<String, Object> metadata) {
    this(recordOption, metadata, null);
  }
  
  /**
   * Get the record data
   * 
   * @return Option containing the record data, or empty for delete records
   */
  public Option<T> getRecordOption() {
    ensureDeserialized();
    return recordOption;
  }
  
  /**
   * Get the record metadata
   * 
   * @return Map containing the record metadata
   */
  public Map<String, Object> getMetadata() {
    ensureDeserialized();
    return metadata;
  }
  
  /**
   * Get the cached ordering value for the record
   * 
   * @return The ordering value
   */
  public Comparable<?> getOrderingValue() {
    return orderingValue;
  }
  
  /**
   * Set the cached ordering value for the record
   * 
   * @param orderingValue The ordering value to set
   */
  public void setOrderingValue(Comparable<?> orderingValue) {
    this.orderingValue = orderingValue;
  }

  /**
   * Serialize the record data and metadata to binary format to save space
   * This is useful when the record is stored in spillable map to reduce memory usage
   */
  @SuppressWarnings("unchecked")
  public void serialize() {
    if (isSerialized) {
      return;
    }
    
    try {
      ByteArrayOutputStream baos = new ByteArrayOutputStream();
      ObjectOutputStream oos = new ObjectOutputStream(baos);
      
      // Serialize record option
      oos.writeBoolean(recordOption != null && recordOption.isPresent());
      if (recordOption != null && recordOption.isPresent()) {
        oos.writeObject(recordOption.get());
      }
      
      // Serialize metadata
      oos.writeObject(metadata);
      
      // Flush and get bytes
      oos.flush();
      serializedData = baos.toByteArray();
      oos.close();
      
      // Clear references to save memory
      recordOption = null;
      metadata = null;
      isSerialized = true;
    } catch (IOException e) {
      throw new RuntimeException("Failed to serialize BufferedRecord", e);
    }
  }
  
  /**
   * Deserialize the record data and metadata from binary format
   * This is called automatically when getRecordOption() or getMetadata() is called
   */
  @SuppressWarnings("unchecked")
  private void deserialize() {
    if (!isSerialized || serializedData == null) {
      return;
    }
    
    try {
      ObjectInputStream ois = SerializationUtils.getObjectInputStream(serializedData);
      
      // Deserialize record option
      boolean hasRecord = ois.readBoolean();
      if (hasRecord) {
        T record = (T) ois.readObject();
        recordOption = Option.of(record);
      } else {
        recordOption = Option.empty();
      }
      
      // Deserialize metadata
      metadata = (Map<String, Object>) ois.readObject();
      
      ois.close();
      isSerialized = false;
      serializedData = null;
    } catch (IOException | ClassNotFoundException e) {
      throw new RuntimeException("Failed to deserialize BufferedRecord", e);
    }
  }
  
  /**
   * Ensure the record is deserialized before accessing fields
   */
  private void ensureDeserialized() {
    if (isSerialized) {
      deserialize();
    }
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
    ensureDeserialized();
    that.ensureDeserialized();
    
    return Objects.equals(recordOption, that.recordOption) &&
           Objects.equals(metadata, that.metadata) &&
           Objects.equals(orderingValue, that.orderingValue);
  }
  
  @Override
  public int hashCode() {
    ensureDeserialized();
    return Objects.hash(recordOption, metadata, orderingValue);
  }
}