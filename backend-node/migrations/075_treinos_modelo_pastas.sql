-- 075 (02/12/2026): PASTAS nas sessões salvas — o treinador cria e nomeia pastas para separar as sessões
-- (ex.: "Pré-temporada", "Goleiros", "Sub-17"). Da CONTA (workspace), como as sessões. Excluir a pasta NÃO apaga
-- as sessões: elas voltam para "Sem pasta" (ON DELETE SET NULL).
BEGIN;
CREATE TABLE IF NOT EXISTS treinos_modelo_pastas (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  workspace_id UUID NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
  nome         VARCHAR(60) NOT NULL,
  created_by   UUID REFERENCES users(id) ON DELETE SET NULL,
  created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE UNIQUE INDEX IF NOT EXISTS treinos_modelo_pastas_nome_unico ON treinos_modelo_pastas (workspace_id, lower(nome));
ALTER TABLE treinos_modelo ADD COLUMN IF NOT EXISTS pasta_id UUID REFERENCES treinos_modelo_pastas(id) ON DELETE SET NULL;
CREATE INDEX IF NOT EXISTS treinos_modelo_pasta_idx ON treinos_modelo (pasta_id);
ALTER TABLE treinos_modelo_pastas OWNER TO sports_admin;
COMMIT;
