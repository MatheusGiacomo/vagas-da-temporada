import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './api.config';
import { Candidato, Candidatura, CandidaturaRequest, StatusCandidatura } from './models';

@Injectable({ providedIn: 'root' })
export class CandidaturasService {
  private readonly http = inject(HttpClient);

  /** Candidato se candidata a uma vaga. */
  candidatar(vagaId: number, dados: CandidaturaRequest): Observable<Candidatura> {
    return this.http.post<Candidatura>(`${API_URL}/vagas/${vagaId}/candidaturas`, dados);
  }

  minhas(): Observable<Candidatura[]> {
    return this.http.get<Candidatura[]>(`${API_URL}/candidaturas/minhas`);
  }

  desistir(id: number): Observable<void> {
    return this.http.delete<void>(`${API_URL}/candidaturas/${id}`);
  }

  /** Empresa aprova ou recusa. */
  alterarStatus(id: number, status: StatusCandidatura): Observable<Candidato> {
    return this.http.patch<Candidato>(`${API_URL}/candidaturas/${id}/status`, { status });
  }
}
