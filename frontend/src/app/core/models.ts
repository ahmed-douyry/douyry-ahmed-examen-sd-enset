export type PersonType = 'PHYSIQUE' | 'MORALE';
export type TransferType = 'NORMAL' | 'INSTANTANE';
export type TransferStatus = 'PENDING' | 'EXECUTED' | 'REJECTED' | 'CANCELED';

export interface Beneficiary {
  id: string;
  nom: string;
  prenom: string;
  rib: string;
  typePersonne: PersonType;
}

export interface CreateBeneficiaryRequest {
  nom: string;
  prenom: string;
  rib: string;
  typePersonne: PersonType;
}

export interface CreateBeneficiaryResponse {
  id: string;
  message: string;
}

export interface Transfer {
  id: string;
  beneficiaryId: string;
  sourceRib: string;
  amount: number;
  description: string;
  date: string;
  type: TransferType;
  status: TransferStatus;
}

export interface CreateTransferRequest {
  beneficiaryId: string;
  sourceRib: string;
  amount: number;
  description: string;
  type: TransferType;
}

export interface TransferWriteResponse {
  id: string;
  status: TransferStatus;
}

export interface ChatResponse {
  answer: string;
}
