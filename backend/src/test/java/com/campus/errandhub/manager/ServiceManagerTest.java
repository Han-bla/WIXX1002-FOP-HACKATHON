package com.campus.errandhub.manager;

import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.exception.ServiceNotFoundException;
import com.campus.errandhub.model.ServiceCategory;
import com.campus.errandhub.model.ServiceListing;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServiceManagerTest {

    private ServiceManager manager;

    @BeforeEach
    void setUp() {
        manager = new ServiceManager();
    }

    private ServiceListing addPrinting(int vendorId) {
        return manager.addService(vendorId, "A4 Printing", "Black and white A4 printing",
                ServiceCategory.PRINTING, 0.20, "Block A", "08:00", "18:00", 10);
    }

    @Test
    void addsAndFindsService() {
        ServiceListing listing = addPrinting(1);

        assertEquals(1, listing.getId());
        assertEquals(1, manager.getServiceCount());
        assertEquals(listing, manager.findById(1));
        assertTrue(listing.isAvailable());
        assertTrue(listing.isOpenAt("09:00"));
        assertFalse(listing.isOpenAt("18:00"));
    }

    @Test
    void searchFiltersByKeywordAndCategory() {
        addPrinting(1);
        manager.addService(2, "Wash and Fold", "Laundry by the kilogram",
                ServiceCategory.LAUNDRY, 4.50, "Block B", "09:00", "20:00", 60);
        manager.addService(1, "Color Printing", "A3 colour posters",
                ServiceCategory.PRINTING, 1.50, "Block A", "08:00", "18:00", 15);

        assertEquals(2, manager.search("print", null, null).length);
        assertEquals(1, manager.search(null, ServiceCategory.LAUNDRY, null).length);
        assertEquals(2, manager.search(null, null, "block a").length);
        assertEquals(1, manager.search("poster", ServiceCategory.PRINTING, null).length);
        assertEquals(0, manager.search("nonexistent", null, null).length);
    }

    @Test
    void deleteCompactsTheArrayAndDoesNotReuseIds() {
        addPrinting(1);
        manager.addService(1, "Binding", "Thesis binding",
                ServiceCategory.PRINTING, 8.00, "Block A", "08:00", "18:00", 20);
        manager.addService(1, "Lamination", "A4 lamination",
                ServiceCategory.PRINTING, 3.00, "Block A", "08:00", "18:00", 10);

        manager.deleteService(2);

        assertEquals(2, manager.getServiceCount());
        ServiceListing[] all = manager.findAll();
        assertEquals(1, all[0].getId());
        assertEquals(3, all[1].getId());
        assertThrows(ServiceNotFoundException.class, () -> manager.findById(2));

        ServiceListing next = addPrinting(1);
        assertEquals(4, next.getId());
    }

    @Test
    void openingHoursMustBeInOrder() {
        assertThrows(InvalidDataException.class, () -> manager.addService(
                1, "Bad Hours", "Closing before opening",
                ServiceCategory.OTHER, 1.00, "Block C", "18:00", "08:00", 10));
    }

    @Test
    void availabilityCanBeToggled() {
        addPrinting(1);
        manager.setAvailability(1, false);
        assertFalse(manager.findById(1).isAvailable());
        manager.setAvailability(1, true);
        assertTrue(manager.findById(1).isAvailable());
    }

    @Test
    void findByVendorOnlyReturnsOwnListings() {
        addPrinting(1);
        addPrinting(2);
        manager.addService(1, "Binding", "Thesis binding",
                ServiceCategory.PRINTING, 8.00, "Block A", "08:00", "18:00", 20);

        assertEquals(2, manager.findByVendor(1).length);
        assertEquals(1, manager.findByVendor(2).length);
        assertEquals(0, manager.findByVendor(3).length);
    }

    @Test
    void negativePriceIsRejected() {
        assertThrows(InvalidDataException.class, () -> manager.addService(
                1, "Free?", "Negative price",
                ServiceCategory.OTHER, -1.00, "Block C", "08:00", "18:00", 10));
    }
}
