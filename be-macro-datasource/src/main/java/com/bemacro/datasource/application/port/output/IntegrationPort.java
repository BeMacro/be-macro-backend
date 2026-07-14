package com.bemacro.datasource.application.port.output;

import com.bemacro.http.model.TestConnectionRequest;
import com.bemacro.http.model.TestConnectionResponse;

/**
 * Port implemented by SCM integration adapters to test connectivity.
 */
public interface IntegrationPort {

    TestConnectionResponse testConnection(TestConnectionRequest request);

}