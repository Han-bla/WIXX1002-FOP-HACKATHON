package com.campus.errandhub.controller;

import com.campus.errandhub.dto.common.MessageResponse;
import com.campus.errandhub.dto.service.AvailabilityResponse;
import com.campus.errandhub.dto.service.CreateServiceRequest;
import com.campus.errandhub.dto.service.ServiceListResponse;
import com.campus.errandhub.dto.service.ServiceResponse;
import com.campus.errandhub.dto.service.UpdateServiceRequest;
import com.campus.errandhub.model.User;
import com.campus.errandhub.service.AuthenticationService;
import com.campus.errandhub.service.ServiceCatalogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Service marketplace endpoints.
 *
 * <p>GET endpoints are public. POST/PUT/DELETE require a VENDOR token, and a
 * vendor may only touch its own listings. An ADMIN may edit or delete any
 * listing.</p>
 */
@RestController
@RequestMapping(path = "/api/services", produces = MediaType.APPLICATION_JSON_VALUE)
public class ServiceController {

    private final ServiceCatalogService serviceCatalogService;
    private final AuthenticationService authenticationService;

    public ServiceController(ServiceCatalogService serviceCatalogService,
                             AuthenticationService authenticationService) {
        this.serviceCatalogService = serviceCatalogService;
        this.authenticationService = authenticationService;
    }

    /**
     * GET /api/services?keyword=print&category=PRINTING&location=Block%20A
     *                  &minPrice=1&maxPrice=20&availableOnly=true&vendorId=2
     * Every parameter is optional. availableOnly defaults to true.
     */
    @GetMapping
    public ServiceListResponse list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) Boolean availableOnly,
            @RequestParam(required = false) Integer vendorId) {
        return serviceCatalogService.search(keyword, category, location,
                minPrice, maxPrice, availableOnly, vendorId);
    }

    @GetMapping("/{id}")
    public ServiceResponse get(@PathVariable int id) {
        return serviceCatalogService.getById(id);
    }

    /** GET /api/services/3/availability?time=10:00 */
    @GetMapping("/{id}/availability")
    public AvailabilityResponse availability(
            @PathVariable int id,
            @RequestParam(required = false) String time) {
        return serviceCatalogService.checkAvailability(id, time);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceResponse create(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
            String authorization,
            @Valid @RequestBody CreateServiceRequest request) {
        User vendor = authenticationService.authenticate(authorization);
        return serviceCatalogService.create(vendor, request);
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ServiceResponse update(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
            String authorization,
            @PathVariable int id,
            @Valid @RequestBody UpdateServiceRequest request) {
        User actor = authenticationService.authenticate(authorization);
        return serviceCatalogService.update(actor, id, request);
    }

    /** Default is a soft delete (deactivate). ?hard=true is admin-only. */
    @DeleteMapping("/{id}")
    public MessageResponse delete(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
            String authorization,
            @PathVariable int id,
            @RequestParam(defaultValue = "false") boolean hard) {
        User actor = authenticationService.authenticate(authorization);
        return serviceCatalogService.delete(actor, id, hard);
    }
}
