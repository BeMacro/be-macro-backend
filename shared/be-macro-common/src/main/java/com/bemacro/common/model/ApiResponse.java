package com.bemacro.common.model;

import com.bemacro.common.context.RequestContext;
import lombok.Builder;
import lombok.Value;
import java.time.Instant;
import java.util.UUID;

@Value
@Builder
public class ApiResponse<T> {
    boolean success;
    T data;
    Object error; // Can be ErrorDetails
    ResponseMetadata metadata;

    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .metadata(ResponseMetadata.create())
                .build();
    }

    public static <T> ApiResponse<T> error(Object error) {
        return ApiResponse.<T>builder()
                .success(false)
                .error(error)
                .metadata(ResponseMetadata.create())
                .build();
    }
}

@Value
@Builder
class ResponseMetadata {
    Instant timestamp;
    String requestId;
    String version;

    public static ResponseMetadata create() {
        String requestId = RequestContext.getRequestId();
        return ResponseMetadata.builder()
                .timestamp(Instant.now())
                .requestId(requestId != null ? requestId : UUID.randomUUID().toString())
                .version("v1")
                .build();
    }
}
