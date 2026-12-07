package ma.enset.transferservice.query.repositories;

import java.util.List;
import ma.enset.transferservice.query.entities.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TransferRepository extends JpaRepository<Transfer,String> {
    List<Transfer> findByBeneficiaryIdOrderByDateDesc(String beneficiaryId);
}
