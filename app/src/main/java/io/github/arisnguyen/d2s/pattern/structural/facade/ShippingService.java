package io.github.arisnguyen.d2s.pattern.structural.facade;

/** Subsystem: carrier booking. */
public interface ShippingService {

    /**
     * Books a shipment.
     *
     * @return the tracking id
     * @throws SubsystemException if the address cannot be served
     */
    String schedule(String orderId, String address);

    /** Compensation for {@link #schedule}. */
    void cancel(String trackingId);
}
