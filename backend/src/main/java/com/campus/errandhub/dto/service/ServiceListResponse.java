package com.campus.errandhub.dto.service;

/** Wrapper so a list response can carry a count without a top-level JSON array. */
public class ServiceListResponse {

    private final int count;
    private final ServiceResponse[] services;

    public ServiceListResponse(int count, ServiceResponse[] services) {
        this.count = count;
        this.services = services;
    }

    public int getCount() {
        return count;
    }

    public ServiceResponse[] getServices() {
        return services;
    }
}
