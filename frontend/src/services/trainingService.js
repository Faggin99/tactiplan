import { api } from './api';
import { createEmptyWeekStructure } from '../modules/training-management/services/microcycleService';
import { cache } from '../utils/cache';

export const trainingService = {
  async getMicrocycle(weekIdentifier, clubId) {
    try {
      const data = await api.get(`/microcycles?week=${weekIdentifier}&club_id=${clubId}`);
      if (!data || !data.id) {
        return { data: createEmptyWeekStructure(weekIdentifier) };
      }
      // Semana com dia faltando (dia apagado): mostra os 7 dias mesmo assim; o dia vazio
      // é criado no 1º uso (o /microcycles/ensure completa os dias que faltam).
      const sessions = Array.isArray(data.sessions) ? data.sessions : [];
      if (sessions.length < 7) {
        const porData = new Map(sessions.map((s) => [String(s.date).split('T')[0], s]));
        const vazia = createEmptyWeekStructure(weekIdentifier);
        data.sessions = vazia.sessions.map((v) => porData.get(v.date) || v);
      }
      return { data };
    } catch (error) {
      console.log('Microcycle not found, returning empty structure');
      return { data: createEmptyWeekStructure(weekIdentifier) };
    }
  },

  // Sessões salvas / modelos de treino (migration 070)
  async listarModelos() {
    const r = await api.get('/treinos-modelo');
    return r.data || [];
  },
  async salvarModelo(sessionId, nome, pastaId = null) {
    return await api.post('/treinos-modelo', { session_id: sessionId, nome, ...(pastaId ? { pasta_id: pastaId } : {}) });
  },
  async renomearModelo(id, nome) {
    return await api.patch(`/treinos-modelo/${id}`, { nome });
  },
  // pastas das sessões salvas (02/12/2026)
  async listarPastas() {
    const r = await api.get('/treinos-modelo/pastas');
    return r?.data || [];
  },
  async criarPasta(nome) { return await api.post('/treinos-modelo/pastas', { nome }); },
  async renomearPasta(id, nome) { return await api.patch(`/treinos-modelo/pastas/${id}`, { nome }); },
  async excluirPasta(id) { return await api.delete(`/treinos-modelo/pastas/${id}`); },
  async moverModelo(id, pastaId) { return await api.patch(`/treinos-modelo/${id}`, { pasta_id: pastaId || null }); },
  async excluirModelo(id) {
    return await api.delete(`/treinos-modelo/${id}`);
  },
  async aplicarModelo(id, sessionId, { substituir = false } = {}) {
    return await api.post(`/treinos-modelo/${id}/aplicar`, { session_id: sessionId, ...(substituir ? { substituir: true } : {}) });
  },

  async ensureMicrocycleStructure(weekIdentifier, clubId) {
    const data = await api.post('/microcycles/ensure', { week: weekIdentifier, club_id: clubId });
    return { data };
  },

  async getSession(sessionId) {
    const data = await api.get(`/sessions/${sessionId}`);
    return { data };
  },

  async updateSession(sessionId, data) {
    // Not used directly - activities are managed individually
    return { data: {} };
  },

  async updateSessionType(sessionId, data) {
    const result = await api.put(`/sessions/${sessionId}/type`, {
      session_type: data.session_type,
      opponent_name: data.opponent_name || null,
      // avaliação: tipos da lista fixa + "Outra" (texto curto)
      ...(data.session_type === 'assessment' ? { assessment_types: data.assessment_types || [], assessment_other: data.assessment_other || null } : {}),
      // treino de transição (só em treino; o servidor zera nos outros tipos)
      ...(typeof data.treino_transicao === 'boolean' ? { treino_transicao: data.session_type === 'training' && data.treino_transicao } : {}),
    });
    return { data: result };
  },

  // Períodos do dia (Manhã/Tarde/Noite). atual = nome do treino que já existe
  // (só quando o dia ainda tem 1 período).
  async addPeriod(sessionId, { novo, atual = null, tipo = 'training', assessment_types = null, assessment_other = null, treino_transicao = false }) {
    const result = await api.post(`/sessions/${sessionId}/periodos`, {
      novo,
      ...(tipo === 'training' && treino_transicao ? { treino_transicao: true } : {}),
      ...(atual ? { atual } : {}),
      ...(tipo === 'assessment' ? { tipo, assessment_types: assessment_types || [], assessment_other: assessment_other || null } : {}),
    });
    return { data: result };
  },

  async renamePeriod(sessionId, periodo) {
    const result = await api.put(`/sessions/${sessionId}/periodo`, { periodo });
    return { data: result };
  },

  async removePeriod(sessionId) {
    const result = await api.delete(`/sessions/${sessionId}/periodo`);
    return { data: result };
  },

  // Distância ideal no dia (km). null limpa.
  async updateSessionDistance(sessionId, avgDistanceKm) {
    const result = await api.put(`/sessions/${sessionId}/distance`, {
      avg_distance_km: avgDistanceKm ?? null,
    });
    return { data: result };
  },

  async updateActivity(activityId, data) {
    const result = await api.put(`/activities/${activityId}`, {
      title_id: data.titleId || data.title_id || null,
      description: data.description || null,
      duration_minutes: data.duration_minutes || data.durationMinutes || null,
      groups: data.groups || data.selectedGroups || [],
      is_rest: data.is_rest || false,
      selectedContents: data.selectedContents || [],
      selectedStages: data.selectedStages || [],
    });
    return { data: result };
  },

  async createActivity(data) {
    const result = await api.post('/activities', {
      block_id: data.block_id,
      title_id: data.titleId || data.title_id || null,
      description: data.description || null,
      duration_minutes: data.duration_minutes || data.durationMinutes || null,
      groups: data.groups || data.selectedGroups || [],
      is_rest: data.is_rest || false,
      selectedContents: data.selectedContents || [],
      selectedStages: data.selectedStages || [],
    });
    return { data: result };
  },

  async upsertActivityForBlock(blockId, data) {
    const result = await api.post('/activities/upsert', {
      block_id: blockId,
      title_id: data.titleId || data.title_id || null,
      description: data.description || null,
      duration_minutes: data.duration_minutes || data.durationMinutes || null,
      groups: data.groups || data.selectedGroups || [],
      is_rest: data.is_rest || false,
      selectedContents: data.selectedContents || [],
      selectedStages: data.selectedStages || [],
    });
    return { data: result };
  },

  async deleteActivityByBlockId(blockId) {
    const result = await api.delete(`/activities/block/${blockId}`);
    return { data: result };
  },

  async getContents() {
    const cacheKey = 'training_contents';
    const cached = cache.get(cacheKey);
    if (cached) return cached;

    const data = await api.get('/contents');
    const result = { data: data || [] };
    cache.set(cacheKey, result, 300000);
    return result;
  },

  async createContent(payload) {
    const data = await api.post('/contents', payload);
    cache.clearPattern?.('training_contents');
    return { data };
  },

  async updateContent(id, payload) {
    const data = await api.put(`/contents/${id}`, payload);
    cache.clearPattern?.('training_contents');
    return { data };
  },

  async deleteContent(id) {
    const data = await api.delete(`/contents/${id}`);
    cache.clearPattern?.('training_contents');
    // Subconteúdos do content deletado caíram com cascade
    cache.clearPattern?.('training_stages');
    return { data };
  },

  async toggleContentActive(id, active) {
    const data = await api.patch(`/contents/${id}/active`, { active });
    cache.clearPattern?.('training_contents');
    return { data };
  },

  async getStages(contentId = null, modality = null) {
    // Cache inclui modality pra não vazar submomentos de modalidade errada entre trocas de clube
    const cacheKey = `training_stages_${contentId || 'all'}_${modality || 'any'}`;
    const cached = cache.get(cacheKey);
    if (cached) return cached;

    const params = new URLSearchParams();
    if (contentId) params.append('content_id', contentId);
    if (modality)  params.append('modality', modality);
    const qs = params.toString() ? `?${params}` : '';
    const data = await api.get(`/stages${qs}`);
    const result = { data: data || [] };
    cache.set(cacheKey, result, 300000);
    return result;
  },

  async createStage(payload) {
    const data = await api.post('/stages', payload);
    cache.clearPattern?.('training_stages');
    return { data };
  },

  async updateStage(id, payload) {
    const data = await api.put(`/stages/${id}`, payload);
    cache.clearPattern?.('training_stages');
    return { data };
  },

  async deleteStage(id) {
    const data = await api.delete(`/stages/${id}`);
    cache.clearPattern?.('training_stages');
    return { data };
  },

  async toggleStageActive(id, active) {
    const data = await api.patch(`/stages/${id}/active`, { active });
    cache.clearPattern?.('training_stages');
    return { data };
  },

  async getTitles(includeArchived = false) {
    const query = includeArchived ? '?includeArchived=true' : '';
    const data = await api.get(`/titles${query}`);
    return { data: data || [] };
  },

  async getTitlesWithContent(includeArchived = false) {
    const query = includeArchived ? '?includeArchived=true' : '';
    const data = await api.get(`/titles/with-content${query}`);
    return { data: data || [] };
  },

  async createTitle(titleData) {
    const data = await api.post('/titles', titleData);
    return { data };
  },

  async updateTitle(titleId, titleData) {
    const data = await api.put(`/titles/${titleId}`, {
      title: titleData.title,
      content_id: titleData.content_id,
      description: titleData.description,
    });
    return { data };
  },

  async archiveTitle(titleId) {
    const data = await api.put(`/titles/${titleId}/archive`);
    return { data };
  },

  async unarchiveTitle(titleId) {
    const data = await api.put(`/titles/${titleId}/unarchive`);
    return { data };
  },

  async getTitleUsageCount(titleId) {
    const data = await api.get(`/titles/${titleId}/usage-count`);
    return { count: data.count || 0 };
  },

  // Anexos — POR ATIVIDADE (bloco). A sessão é derivada da atividade no backend.
  async uploadActivityFile(activityId, file, title, sessionId = null) {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('activity_id', activityId);
    // session_id é ignorado pelo backend atual (deriva da atividade); vai junto só
    // pra compatibilidade durante a publicação.
    if (sessionId) formData.append('session_id', sessionId);
    formData.append('title', title || '');
    const data = await api.upload('/files/upload', formData);
    return { data };
  },

  async renameSessionFile(fileId, title) {
    const data = await api.patch(`/files/${fileId}`, { title });
    return { data };
  },

  // Lista os anexos do dia; cada um vem com activity_id + block_id (distribuir por aba).
  async getSessionFiles(sessionId) {
    const data = await api.get(`/files/session/${sessionId}`);
    return { data: data || [] };
  },

  async deleteSessionFile(fileId) {
    await api.delete(`/files/${fileId}`);
    return { data: { message: 'Arquivo deletado' } };
  },

  async getSessionFile(fileId) {
    const data = await api.get(`/files/${fileId}`);
    return { data };
  },

  // Statistics
  async getStats(params = {}) {
    const queryParams = new URLSearchParams();
    if (params.period) queryParams.append('period', params.period);
    if (params.start_date) queryParams.append('start_date', params.start_date);
    if (params.end_date) queryParams.append('end_date', params.end_date);
    if (params.clubId) queryParams.append('clubId', params.clubId);

    const query = queryParams.toString();
    const data = await api.get(`/stats/training${query ? '?' + query : ''}`);
    return { data };
  },
};
