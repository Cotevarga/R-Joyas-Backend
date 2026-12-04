package cl.rjoyas.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReservationExpirationScheduler {
 private final OrderService orders;

 public ReservationExpirationScheduler(OrderService orders) {
  this.orders = orders;
 }

 @Scheduled(fixedDelayString = "${app.inventory.reservation-cleanup-ms:60000}")
 public void expireReservations() {
  orders.expirePendingReservations();
 }
}
