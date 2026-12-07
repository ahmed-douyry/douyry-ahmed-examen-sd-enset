package ma.enset.transferservice.query.dto;

import java.util.List;
import ma.enset.transferservice.query.entities.Transfer;
public record TransfersResponse(List<Transfer> transfers) {}
