package cl.rjoyas.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="credit_notes")
public class CreditNote {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,unique=true) private String code;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="order_id",nullable=false) private PurchaseOrder order;
 @Column(nullable=false,length=1000) private String reason;
 @Column(name="amount",nullable=false) private BigDecimal amount;
 @Column(name="created_at",nullable=false) @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") private LocalDateTime createdAt=LocalDateTime.now();
 @OneToMany(mappedBy="creditNote",cascade=CascadeType.ALL,orphanRemoval=true)
 private List<CreditNoteLine> items=new ArrayList<>();

 public Long getId(){return id;} public String getCode(){return code;} public void setCode(String v){code=v;}
 public PurchaseOrder getOrder(){return order;} public void setOrder(PurchaseOrder v){order=v;}
 public String getReason(){return reason;} public void setReason(String v){reason=v;}
 public BigDecimal getAmount(){return amount;} public void setAmount(BigDecimal v){amount=v;}
 public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){createdAt=v;}
 public List<CreditNoteLine> getItems(){return items;}
 public void addItem(CreditNoteLine item){items.add(item);item.setCreditNote(this);}
}
