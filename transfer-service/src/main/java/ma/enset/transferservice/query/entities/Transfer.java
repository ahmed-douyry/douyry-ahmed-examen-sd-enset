package ma.enset.transferservice.query.entities;

import java.math.BigDecimal;
import java.time.Instant;
import jakarta.persistence.*;
import ma.enset.transferservice.enums.*;
import ma.enset.transferservice.events.TransferCreatedEvent;

@Entity
@Table(name="transfers")
public class Transfer {
    @Id private String id;
    @Column(nullable=false) private String beneficiaryId;
    @Column(nullable=false, length=24) private String sourceRib;
    @Column(nullable=false, precision=19, scale=2) private BigDecimal amount;
    @Column(nullable=false, length=500) private String description;
    @Column(nullable=false) private Instant date;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private TransferType type;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private TransferStatus status;

    protected Transfer() {}
    public Transfer(TransferCreatedEvent event) {
        id=event.id(); beneficiaryId=event.beneficiaryId(); sourceRib=event.sourceRib();
        amount=event.amount(); description=event.description(); date=event.date();
        type=event.type(); status=event.status();
    }
    public String getId() { return id; }
    public String getBeneficiaryId() { return beneficiaryId; }
    public String getSourceRib() { return sourceRib; }
    public BigDecimal getAmount() { return amount; }
    public String getDescription() { return description; }
    public Instant getDate() { return date; }
    public TransferType getType() { return type; }
    public TransferStatus getStatus() { return status; }
    public void setStatus(TransferStatus status) { this.status=status; }
}
