package ma.enset.beneficiaryservice.query.entities;
import jakarta.persistence.*;
import ma.enset.beneficiaryservice.enums.PersonType;
@Entity
@Table(name="beneficiaries")
public class Beneficiary {
    @Id private String id;
    @Column(nullable=false, length=100) private String nom;
    @Column(nullable=false, length=100) private String prenom;
    @Column(nullable=false, length=24) private String rib;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private PersonType typePersonne;
    protected Beneficiary() {}
    public Beneficiary(String id, String nom, String prenom, String rib, PersonType typePersonne) {
        this.id=id; this.nom=nom; this.prenom=prenom; this.rib=rib; this.typePersonne=typePersonne;
    }
    public String getId() { return id; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public String getRib() { return rib; }
    public PersonType getTypePersonne() { return typePersonne; }
}
