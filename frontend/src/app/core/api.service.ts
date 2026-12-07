import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom, Observable } from 'rxjs';
import {
  Beneficiary,
  ChatResponse,
  CreateBeneficiaryRequest,
  CreateBeneficiaryResponse,
  CreateTransferRequest,
  Transfer,
  TransferStatus,
  TransferWriteResponse
} from './models';

export const API_BASE_URL = '/api';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  getBeneficiaries(): Observable<Beneficiary[]> {
    return this.http.get<Beneficiary[]>(`${API_BASE_URL}/beneficiaries`);
  }

  createBeneficiary(request: CreateBeneficiaryRequest): Observable<CreateBeneficiaryResponse> {
    return this.http.post<CreateBeneficiaryResponse>(`${API_BASE_URL}/beneficiaries`, request);
  }

  getTransfers(beneficiaryId?: string): Observable<Transfer[]> {
    let params = new HttpParams();
    if (beneficiaryId) {
      params = params.set('beneficiaryId', beneficiaryId);
    }
    return this.http.get<Transfer[]>(`${API_BASE_URL}/transfers`, { params });
  }

  createTransfer(request: CreateTransferRequest): Observable<TransferWriteResponse> {
    return this.http.post<TransferWriteResponse>(`${API_BASE_URL}/transfers`, request);
  }

  updateTransferStatus(id: string, status: TransferStatus): Observable<TransferWriteResponse> {
    return this.http.patch<TransferWriteResponse>(`${API_BASE_URL}/transfers/${id}/status`, {
      status
    });
  }

  sendChatMessage(message: string): Observable<ChatResponse> {
    return this.http.post<ChatResponse>(`${API_BASE_URL}/chat`, { message });
  }

  async waitForProjection<T>(
    read: () => Observable<T>,
    isVisible: (snapshot: T) => boolean
  ): Promise<{ snapshot: T; confirmed: boolean }> {
    let latest!: T;
    let readSucceeded = false;
    let lastError: unknown;

    for (let attempt = 0; attempt < 5; attempt += 1) {
      if (attempt > 0) {
        await new Promise<void>((resolve) => setTimeout(resolve, 220 * attempt));
      }

      try {
        latest = await firstValueFrom(read());
        readSucceeded = true;
        if (isVisible(latest)) {
          return { snapshot: latest, confirmed: true };
        }
      } catch (error: unknown) {
        lastError = error;
      }
    }

    if (!readSucceeded) {
      throw lastError;
    }

    return { snapshot: latest, confirmed: false };
  }
}

export function apiErrorMessage(error: unknown, fallback: string): string {
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }

  const body: unknown = error.error;
  if (typeof body === 'string' && body.trim()) {
    return body.trim();
  }

  if (body && typeof body === 'object') {
    const payload = body as Record<string, unknown>;
    for (const key of ['message', 'detail', 'title', 'error']) {
      const value = payload[key];
      if (typeof value === 'string' && value.trim() && value !== 'Bad Gateway') {
        return value.trim();
      }
    }
  }

  if (error.status === 0) {
    return 'La passerelle locale est inaccessible. Vérifiez que les services sont démarrés.';
  }
  if (error.status === 502) {
    return 'La passerelle ne peut pas joindre le service demandé (502).';
  }
  if (error.status === 503) {
    return 'Le service demandé est indisponible (503).';
  }

  return fallback;
}
