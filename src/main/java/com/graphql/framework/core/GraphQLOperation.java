package com.graphql.framework.core;

/**
 * Enumerates the types of GraphQL operations.
 */
public enum GraphQLOperation {

    QUERY("query"),
    MUTATION("mutation");

    private final String operationType;

    GraphQLOperation(String operationType) {
        this.operationType = operationType;
    }

    public String getOperationType() {
        return operationType;
    }
}
