package cl.rjoyas.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name="commune_shipping_rates",uniqueConstraints=@UniqueConstraint(columnNames={"region","commune"}))
public class CommuneShippingRate {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String region;
 @Column(nullable=false) private String commune;
 @Column(name="shipping_cost",nullable=false,precision=12,scale=0) private BigDecimal shippingCost=BigDecimal.ZERO;
 @Column(nullable=false) private boolean enabled=false;
 public Long getId(){return id;} public String getRegion(){return region;} public void setRegion(String value){region=value;}
 public String getCommune(){return commune;} public void setCommune(String value){commune=value;}
 public BigDecimal getShippingCost(){return shippingCost;} public void setShippingCost(BigDecimal value){shippingCost=value;}
 public boolean isEnabled(){return enabled;} public void setEnabled(boolean value){enabled=value;}
}
