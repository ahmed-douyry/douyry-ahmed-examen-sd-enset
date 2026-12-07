package ma.enset.beneficiaryservice.query.repositories;
import ma.enset.beneficiaryservice.query.entities.Beneficiary;
import org.springframework.data.jpa.repository.JpaRepository;
public interface BeneficiaryRepository extends JpaRepository<Beneficiary, String> {}
