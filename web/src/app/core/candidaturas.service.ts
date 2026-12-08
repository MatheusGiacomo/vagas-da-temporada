import { HttpClient, HttpEvent, HttpResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './api.config';
import { ArquivoPreparado } from './arquivos';
import { Candidato, Candidatura, CandidaturaRequest, StatusCandidatura } from './models';

@Injectable({ providedIn: 'root' })
export class CandidaturasService {
  private readonly http = inject(HttpClient);

  /**
   * Candidato se candidata a uma vaga. Com currículo novo, vai como multipart
   * (parte "dados" em JSON + parte "curriculo") e devolve os eventos de progresso do envio;
   * sem arquivo, vai como JSON.
   */
  candidatar(vagaId: number, dados: CandidaturaRequest, curriculo?: ArquivoPreparado | null): Observable<HttpEvent<Candidatura>> {
    const url = `${API_URL}/vagas/${vagaId}/candidaturas`;
    if (!curriculo) {
      return this.http.post<Candidatura>(url, dados, { observe: 'events' });
    }
    const formulario = new FormData();
    formulario.append('dados', new Blob([JSON.stringify(dados)], { type: 'application/json' }));
    formulario.append('curriculo', curriculo.blob, curriculo.nome);
    return this.http.post<Candidatura>(url, formulario, { observe: 'events', reportProgress: true });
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

  /** Currículo de uma candidatura (só o candidato e a empresa da vaga conseguem). */
  baixarCurriculo(candidaturaId: number): Observable<HttpResponse<Blob>> {
    return this.http.get(`${API_URL}/candidaturas/${candidaturaId}/curriculo`, {
      responseType: 'blob',
      observe: 'response',
    });
  }
}
