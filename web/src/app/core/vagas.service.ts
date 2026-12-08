import { HttpClient, HttpParams, HttpResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './api.config';
import { Candidato, Empresa, Resumo, Segmento, Vaga, VagaRequest } from './models';

@Injectable({ providedIn: 'root' })
export class VagasService {
  private readonly http = inject(HttpClient);

  // ---------- público ----------

  pesquisar(filtro: { cargo?: string | null; segmento?: Segmento | null } = {}): Observable<Vaga[]> {
    let params = new HttpParams();
    if (filtro.cargo?.trim()) params = params.set('cargo', filtro.cargo.trim());
    if (filtro.segmento) params = params.set('segmento', filtro.segmento);
    return this.http.get<Vaga[]>(`${API_URL}/vagas`, { params });
  }

  buscar(id: number): Observable<Vaga> {
    return this.http.get<Vaga>(`${API_URL}/vagas/${id}`);
  }

  resumo(): Observable<Resumo> {
    return this.http.get<Resumo>(`${API_URL}/vagas/resumo`);
  }

  // ---------- empresa ----------

  minhaEmpresa(): Observable<Empresa> {
    return this.http.get<Empresa>(`${API_URL}/empresas/minha`);
  }

  minhasVagas(): Observable<Vaga[]> {
    return this.http.get<Vaga[]>(`${API_URL}/empresas/minha/vagas`);
  }

  criar(dados: VagaRequest): Observable<Vaga> {
    return this.http.post<Vaga>(`${API_URL}/vagas`, dados);
  }

  atualizar(id: number, dados: VagaRequest): Observable<Vaga> {
    return this.http.put<Vaga>(`${API_URL}/vagas/${id}`, dados);
  }

  excluir(id: number): Observable<void> {
    return this.http.delete<void>(`${API_URL}/vagas/${id}`);
  }

  candidatos(vagaId: number): Observable<Candidato[]> {
    return this.http.get<Candidato[]>(`${API_URL}/vagas/${vagaId}/candidaturas`);
  }

  /** Planilha CSV dos candidatos (o nome do arquivo vem no Content-Disposition). */
  exportarCandidatos(vagaId: number): Observable<HttpResponse<Blob>> {
    return this.http.get(`${API_URL}/vagas/${vagaId}/candidaturas/exportar`, {
      observe: 'response',
      responseType: 'blob',
    });
  }
}
