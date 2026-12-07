# Sports Platform - Contexto Completo do Projeto

## O que e este projeto
Plataforma web para treinadores de futebol/futsal. Funcionalidades:
- Gestao de treinos semanais (microciclos com 7 sessoes, cada uma com 6 blocos de atividades)
- Gestao de jogos (escalacao, eventos ao vivo, estatisticas)
- Plantel de atletas (agrupados em G1/G2/G3/Transicao/DM)
- Multi-clube (cada usuario pode ter varios clubes)
- Quadro tatico interativo (campo 2D com jogadores, animacao, exportacao de video)
- Estatisticas e relatorios com graficos

## Stack
- **Frontend**: React 19 + Vite + Tailwind CSS 4 + Konva.js (canvas tatico)
- **Backend**: Node.js + Express + PostgreSQL self-hosted
- **Auth**: JWT (7d), bcrypt
- **Storage**: Local filesystem + Nginx
- **Email transacional**: Brevo SMTP (dominio faggin.com.br autenticado)
- **Pagamentos**: Mercado Pago (Assinaturas)
- **Monitoramento**: Sentry
- **Desktop**: Electron (empacota frontend)

## Dominio e Infraestrutura
- **Landing**: tactiplan.faggin.com.br (servida por nginx em /var/www/sports-platform/landing/)
- **App**: app.tactiplan.faggin.com.br (SPA Vite build em /var/www/sports-platform/frontend/dist/)
- **VPS IP**: 207.246.114.192
- **Stack VPS**: Node.js 20 + PostgreSQL 16 + Nginx + PM2 + Certbot

## Arquitetura Multi-Tenant
Cada usuario e um "tenant". Todas as tabelas tem `tenant_id` que referencia `users.id`.
Isolamento feito na camada da API (WHERE tenant_id = usuario_logado).

## Banco de Dados - 16 Tabelas
O schema completo esta em MIGRATION_VPS.md secao 2.2.
Tabelas principais: users, clubs, athletes, training_microcycles, training_sessions,
training_activity_blocks, training_activities, contents, stages, activity_titles,
training_activity_contents, training_activity_stages, training_activity_files,
match_players, match_events, tactical_plays.

## Endpoints da API
Todos os endpoints estao documentados em MIGRATION_VPS.md secao "FASE 3".
Resumo: /api/auth/*, /api/clubs/*, /api/athletes/*, /api/microcycles/*,
/api/sessions/*, /api/contents, /api/stages, /api/titles/*, /api/games/*,
/api/stats/*, /api/plays/*, /api/files/*, /api/competitions/*, /api/external/*

## Multi-clube (21/10/2026: 1 clube ATIVO + arquivados sem limite)
- Plano Clube / Clube Anual: `features.max_clubs = 1` clube ATIVO. Lifetime / admin: ilimitado.
- Arquivar: `clubs.archived_at` (migration 055). Clube arquivado = só leitura (histórico e relatórios),
  some do seletor (fica em "Arquivados" na tela Cadastros › Clubes) e NÃO conta no limite.
  `POST /api/clubs/:id/archive` · `POST /api/clubs/:id/unarchive` (402 ADDON_REQUIRED sem vaga) · `GET /api/clubs/limit`.
  Trava de escrita: `src/utils/clubArquivado.js` (chamada no fim do authMiddleware) → 409 `CLUB_ARCHIVED`.
- Add-on: `subscriptions.extra_club_slots` (INT) soma clubes ATIVOS extras (R$20/mês). Sem tela de compra:
  "fale com a gente" → `UPDATE subscriptions SET extra_club_slots = 1 WHERE id = ...`
- `workspaces.tipo` ('clube' | 'comissao' | NULL): "Você é" do cadastro; só ajusta textos (`PUT /api/workspaces/:id/tipo`).
- Biblioteca da CONTA (vale pra todos os clubes): conteúdos, submomentos (stages), títulos de atividade
  e jogadas do quadro (`tactical_plays`, desde 21/10/2026). Em jogadas, `club_id` é só "criada em"
  (gravado na criação, não filtra a lista, não muda ao editar; a lista mostra "criada em <clube>").
  Clube arquivado não trava biblioteca nem jogadas (ISENTAS em `clubArquivado.js`).
- Nomes de pessoas (users.name, athletes.name) passam por `formatarNome` ao salvar
  (`backend-node/src/utils/formatarNome.js` = `frontend/src/lib/formatarNome.js`, teste de paridade).

## Integração externa de dados (api-football)
- Status: estrutura pronta, **NÃO ATIVADA**. Sem `API_FOOTBALL_KEY` no .env os
  endpoints respondem 503 e o botão "Importar jogos" não aparece no frontend.
- Pra ativar: assinar plano em https://dashboard.api-football.com (US$ 19/mês Pro),
  setar `API_FOOTBALL_KEY=<chave>` no .env do backend-node e `pm2 reload sports-api`.
- IDs úteis (Brasil): Série A=71, B=72, C=75, **D=80**, Copa do Brasil=73.
- Endpoints backend (todos exigem auth):
  - GET  /api/external/status — lista providers e flag enabled
  - GET  /api/external/api-football/teams?search=Uberlandia
  - GET  /api/external/api-football/leagues?country=Brazil&season=2026
  - GET  /api/external/api-football/preview?league_id=80&season=2026&team_id=...
  - POST /api/external/api-football/import (body: competition_id, team_id, league_id, season, event_ids[])
- Frontend: CompetitionsConfigPage detecta enabled via `externalApiService.isApiFootballEnabled()`
  e renderiza um ícone Download em cada linha de campeonato → abre `ImportFixturesModal`
  (modal de 3 passos: buscar time → liga+temporada → preview com checkbox).
- Dedup: jogos importados ficam com `external_event_id` + `external_provider`. Reimportar
  o mesmo fixture faz UPDATE no lugar de INSERT.
- `external_locked_at`: se um coach editar manualmente um jogo importado, marcar essa coluna
  via UPDATE faz o futuro sync incremental ignorar. (Hoje só dedup; sync cron diário não
  implementado — sai num sprint futuro se a feature decolar.)

## Billing (Assinaturas) — F1 (15/10/2026): SEM plano Free
- Desde 21/10/2026 SÓ o Clube é vendido: `clube` R$120/mês e `clube_annual` R$1.200/ano (migration 054;
  dono + 5 convidados, até 5 categorias, 1 clube ativo). `pro`/`pro_annual` ("Essencial") estão is_active=false:
  só exibem o nome de assinaturas antigas. Nomes em `shared/planos.json` (fonte única back+front); ids internos não mudam.
- `billing.getEffectiveSubscription({userId, workspaceId})` decide pelo DONO da workspace: admin → cortesia
  (`users.cortesia_permanente` ou `LIFETIME_EMAILS`) → assinatura paga usável → senão SÓ LEITURA
  (`plan_id='inactive'`, `read_only=true`). O plano `free` não dá mais acesso.
- `requireActiveSubscription`: escrita em conta só leitura → 402 `READ_ONLY` (exceções: auth, conta, billing, admin,
  invites, workspaces, `microcycles/ensure`, dismiss de aviso). `/api/plays` segue com 402 `PLAN_REQUIRED` por feature.
- Convites: limite por `billing.limiteConvidados` (402 `MEMBER_LIMIT`), no convite e no aceite.
- Checkout exige `conta_nome`, `responsavel_nome`, `responsavel_documento` (CPF/CNPJ com DV) → `workspaces.responsavel_*`.
- Cadastro não cria assinatura (env `SIGNUP_TRIAL_DAYS>0` ainda liga avaliação do plano de entrada).
- Admin: `POST /api/admin/users/:id/cortesia {ativo, motivo}`. Virada: `backend-node/scripts/virada-f1.js` (dry-run padrão).
- Integracao Mercado Pago (Preapproval / Assinaturas recorrentes); webhook `POST /api/billing/webhook` (HMAC SHA-256).
  IAP iOS via RevenueCat (`/api/billing/revenuecat/webhook`, SANDBOX ignorado salvo env).

## Status atual da migracao
Frontend totalmente migrado para a API Node.js. Sem referencias ativas ao Supabase.

## Convencoes
- Datas sempre em UTC no banco, formatadas em pt-BR no frontend
- Semanas identificadas como "YYYY-WW" (ISO week)
- UUIDs para todas as PKs (gen_random_uuid())
- Senhas com bcrypt
- JWT para auth (exp 7 dias)
- Upload de arquivos: max 50MB, tipos permitidos: imagens, video, PDF

## App nativo (T1, 21/10/2026): token do app também abre o web
- `authMiddleware` aceita `Bearer tpa_…` (app_sessions, migration 056) além do JWT: valida pelo hash
  (não revogado, não vencido, conta não removida, renova com o uso) e monta o MESMO `req.user`
  (`req.user.viaApp = true`, `req.appSessao`). `requireActiveSubscription` também reconhece o token
  (só leitura 402 vale no app). Token do app NÃO abre `/api/admin/*` nem `/api/billing/*` (403 ROTA_FORA_DO_APP).
  Banco fora na conferência = 503 (nunca 401: o app sai da conta em qualquer 401).
- Trocar/redefinir a senha no web (`PUT /api/auth/password`, `POST /api/auth/reset`) revoga TODAS as
  sessões do app da pessoa (`appSessoes.revogarTodasDoUsuario`).
- `POST /api/app/convites/:token/recusar` (BFF): só o dono do e-mail, só pendente; apaga o convite.
- Testes: `tests/app-token-web.test.js` (revogado/vencido 401, workspace alheia, 402 READ_ONLY, 409 CLUB_ARCHIVED).

## App nativo T3 (22/10/2026): Elenco, Staff, Estatísticas, Cadastros
- Usa as rotas do web com o token do app. Novidades no servidor: `POST /api/reports/plantel {club_id}` (athletes:view,
  PDF por grupo), `GET /api/clubs/:id/members` com `permissions` e `limite_convidados`, `POST …/members/:id/resend`.
- Paridade: `native/paridade/t3.json` gerado do web por `native/paridade/gerar-t3.mjs` (teste `paridade-app-t3`).

## Períodos do dia (22/10/2026): Manhã · Tarde · Noite
- Cada período = 1 linha de `training_sessions` (mesma data/clube/workspace) com `periodo` ('manha'|'tarde'|'noite');
  dia de período único = `periodo` NULL (todos os dados antigos). Migrations 057 (coluna + único
  `(workspace_id, date, club_id, COALESCE(periodo,'unico'))`) e 058 (larga o único antigo). Ordem pelo nome.
- Regras (`src/services/periodos.js`): máx 3; descanso é do dia inteiro (só com 1 período); 1 período de jogo por dia
  (os outros são treino — "Manhã treino + Tarde jogo"). Tipo fica em cada período (`session_type`).
- API: `POST /api/sessions/:id/periodos {novo, atual?}` (atual = nome do treino que já existia, obrigatório no 1º),
  `PUT /api/sessions/:id/periodo {periodo}` (trocar horário), `DELETE /api/sessions/:id/periodo` (apaga atividades,
  anexos e arquivos; sobrando 1, ele mantém o nome). `ensure` usa `ON CONFLICT DO NOTHING`.
- `GET /api/microcycles`: `sessions` continua 1 por dia (o 1º período) — compatível com o app T1/T2;
  dia com 2+ períodos traz `periodos` (cada um completo, com blocos).
- Estatísticas: o dia conta 1 sessão; minutos/pilares/conteúdos/predominância/distância somam os períodos.
  ⚠️ MUDOU 12/11/2026 (opção B do dono): `totals.sessions` = TREINOS (cada período com atividade) e `totals.days` = dias
  de treino (Manhã+Tarde = 2 sessões em 1 dia). Tela/PDFs mostram "Sessões" com "em N dias" e média por sessão (e por dia).
  Predominância e presença (pilar, conteúdo, submomento) também por TREINO (período) desde 12/11.
  Relatórios: ficha com os períodos em sequência (`so_periodo: true` = só o de session_id), semana com "90+60".
- Testes: `tests/periodos.test.js` e `tests/periodos-db.test.js` (Postgres descartável via `PERIODOS_TEST_DB`;
  banco `sports_periodos_test` = schema de prod + 057/058).
- Desde 22/10 (noite): TODO dia de treino mostra o período. `periodo` NULL continua no banco (SEM migração de dados)
  e vale **Manhã** (`periodoEfetivo` no back, `lib/periodos.js` no front, Kit/Kotlin no app). `PUT …/periodo` vale
  também no dia de 1 período (não descanso); `POST …/periodos` sem `atual` usa o nome do dia (ou Manhã); remover
  período NÃO volta a NULL (o que sobra mantém o nome). Programação: "Manhã · Tático" numa linha (reticências).
  Jogo e descanso de período único: sem período (só "Jogo"/"Descanso"). Ficha de 1 período: "· Manhã" no título.

## Período de AVALIAÇÃO (22/10/2026)
- `session_type = 'assessment'` ("Avaliação"), por período como os outros tipos. Migration 059 (só ADD):
  `training_sessions.assessment_types TEXT[]` (lista fixa: fisica, tecnica, tatica, fisiologica, antropometrica,
  psicologica, outra) + `assessment_other VARCHAR(60)` (texto de "Outra"; texto implica 'outra'; 'outra' exige texto).
- Regras (`src/services/periodos.js`: `normalizarAvaliacao`, `rotulosAvaliacao`, `ehAvaliacao`): fica ao lado de treino
  ou jogo, ou sozinha; descanso segue do dia inteiro; 1 jogo por dia. SEM blocos (os 6 blocos continuam no banco,
  só não aparecem). Mostra o período como o treino ("Manhã · Avaliação").
- API: `PUT /api/sessions/:id/type {session_type:'assessment', assessment_types, assessment_other}` (outros tipos zeram
  os campos); `POST /api/sessions/:id/periodos {novo, atual?, tipo:'training'|'assessment', assessment_types?, assessment_other?}`.
  400 `AVALIACAO_INVALIDA`.
- Decisão do dono: avaliação NÃO aparece nas estatísticas (nem minutos, pilares, sessões, nem contagem própria).
  `getTrainingStats` ignora os períodos de avaliação (e atividades antigas deles); `getPeriodSessions` devolve 0 minutos.
- Aparece: Programação (estado AVALIAÇÃO + tipos na coluna, 1ª linha e carrossel), ficha do dia (card
  "Avaliação · tipos"), PDF da semana (dia com etiqueta AVALIAÇÃO e os tipos; dia misto "Treino + Avaliação"), app (Semana/Dia).
- Paridade do app: `native/paridade/avaliacao.json` gerado de `frontend/src/lib/periodos.js` por
  `native/paridade/gerar-avaliacao.mjs` (`--check`). Mexeu no lib → regere e comite o JSON.
- Divisão "90+60" (web, PDF, app) só quando 2+ períodos TÊM minutos — nunca "125+0" (`divisaoMinutos`).
- PDF de treino, MICROCICLO: barra fina horizontal empilhada pelos pilares do dia (`sessionsByDate[].pillarMinutes`,
  cada atividade no pilar do 1º conteúdo), comprimento proporcional ao maior dia, total em destaque; dia sem minutos "—".
  Períodos longos: coluna por semana empilhada pelos pilares.
- Testes: `tests/avaliacao.test.js` (puro) e `tests/avaliacao-db.test.js` (banco descartável `PERIODOS_TEST_DB`, com 059).

## App nativo T5 (22/10/2026): QUADRO TÁTICO nativo (iOS SwiftUI + Android Compose)
- Aba Quadro: jogadas da CONTA (`/api/plays` como está), busca, "criada em <clube>", criar/duplicar/renomear/excluir
  (`tactical:edit` + conta com assinatura; só leitura = só assistir). Assistir EM PÉ (play 0,5–2×, trajetórias);
  editor DEITADO (iOS: AppDelegate + `forcarOrientacao`; Android: `requestedOrientation` num Dialog de tela cheia).
- Mesmo formato do web (keyframes/elements/drawings, ids `tipo-<ms>-<n>`): o app guarda cada peça/desenho/quadro
  como JSON cru e só mexe nas chaves que o web mexe; salvar = `{...getPlayData(), name, description, club_id}`.
- Desenho nativo (CoreGraphics / android.graphics) copiado do FieldBackground/PlayerToken/BallToken/MarkerToken/
  DrawingLayer/TrajectoryLayer; o MESMO desenho gera o vídeo MP4 (AVAssetWriter / MediaCodec+MediaMuxer) no
  ritmo do web: 30 fps, 46 imagens por transição + 1 s parado (`linhaDoVideo`).
- Paridade: `native/paridade/quadro.json` gerado por `native/paridade/gerar-quadro.mjs` (executa o
  `useTacticalBoard.js` com um React mínimo + fieldDimensions/defaultFormations/interpolation + Konva); teste
  `paridade-app-quadro`. Mexeu no quadro do web → regere e rode Kit/Android.
- Migration 060: `tactical_plays.field_type` aceita `football_7` (antes o web oferecia F7 e salvar dava 500).

## Relatórios/estatísticas (24/10/2026)
- Estatísticas de jogos: filtro `competition_id` (id | 'none' = sem campeonato) em `GET /api/stats/games` e no PDF `jogos`.
- `POST /api/reports/jogo {session_id}`: relatório de UM jogo (template `templates/jogo.js`, builder `buildGameSheet`);
  web: menu Exportar do modal do jogo ("Convocação (PDF)" + "Relatório do jogo (PDF)"); app: menu do ícone compartilhar do jogo.
- `POST /api/reports/semana {club_id, start_date, end_date}` (7 dias, training:view): PROGRAMAÇÃO da semana (A4 paisagem,
  template `templates/semana.js`, builder `buildWeekProgram`) — resumo da tela (dias, períodos "Manhã · Tático", blocos,
  jogo/descanso/avaliação, minutos/km), com as fotos do modal. É o "Exportar semana" do web e do app (antes era o `treino`).
- Estatísticas › Jogos (web e app): filtro de campeonato e de JOGO (`session_id` em `/api/stats/games`); com um jogo
  escolhido a tela mostra só ele e o Exportar gera o Relatório do jogo (`jogo`). Kotlin/Swift: `opcoesCampeonato`, `opcoesJogo`.
- Plantel: o web usa o PDF do servidor (`plantel`, aceita `category_id`); jsPDF saiu. Coluna "Último clube".
- PDF da semana: dia com 2+ períodos lista cada período (conteúdo + minutos) — `sessionsByDate[].contentsByPeriod`.

## Ajustes de 26/10/2026
- Fotos dos PDFs (ficha/semana): legenda EM CIMA da foto; título = a ATIVIDADE (título da atividade ou os conteúdos),
  embaixo o bloco e o título digitado do anexo (`captionFor`). Minuto médio da troca saiu de tudo (tela, PDF, app).
- Programação da semana (`semana`): FAIXAS por período (Manhã/Tarde/Noite) quando algum dia tem 2+ períodos — cada
  período vai para a linha do seu nome; descanso, dia vazio e jogo de período único ocupam a coluna (`d.span`, `vm.bandas`).
- Migration 061: `training_sessions.match_kickoff` / `match_venue` / `match_meet_time` (Horário, Local do jogo,
  Apresentação). `POST /api/games/:id` só mexe neles quando a chave vem no corpo (app antigo não apaga).
  "Local" Casa/Fora virou "Mando" na tela.
- Convocação PDF: horário/local/apresentação no topo, SEM a formação; `tamanho_fonte` normal|grande|muito_grande
  (menu Exportar do jogo, web e app).
- Arrastar na escalação: web `lib/lineupDrag.js` (pointer events; campo, reservas pela alça ⋮⋮ e titulares sem vaga);
  app (iOS/Android) arrasta dentro do campo. Regra única `soltar`/`dropOnSlot`: titular troca de vaga; reserva entra e
  o ocupante vai para as reservas.

## Análise do adversário (27/10/2026)
- Modelo do dono: Analise_Flamengo_Libertadores_2026.pptx. Migration 062 `opponent_analyses` (1 por jogo, `data` JSONB).
  `src/services/analiseAdversario.js` → `normalizar` (ÚNICA porta de entrada; corta textos, tira vazios, enums) e
  `secoesPreenchidas`. `GET/PUT /api/games/:id/analise` (games:view/edit).
- PDF `POST /api/reports/analise {session_id}` (A4 paisagem): capa (dados do jogo + fase/ida/técnico) + 1 página por
  seção PREENCHIDA (vazio não aparece; análise individual 2 por página). Formação do rival é texto livre →
  `formacaoLivre.js` (servidor) = `frontend/src/lib/formacaoLivre.js` (teste de paridade).
- Web: botão "Análise do adversário" no cabeçalho do modal do jogo (`OpponentAnalysisModal.jsx`, 13 seções, campos
  fora do componente via Context para não perder o foco) + item no Exportar.
- App (iOS/Android): menu do jogo › "Preencher análise do adversário" → lista das 13 seções → formulário gerado por
  um ESQUEMA (Kit `Analise.swift` / `dados/jogo/Analise.kt`, JSON cru por caminho) + "Análise do adversário (PDF)".
  Paridade: `native/paridade/analise.json` (gerar-analise.js; formato vazio/exemplo + vagas) — mexeu no
  `normalizar` ou no `formacaoLivre` → regere (o npm test do backend falha se ficar velho).
- Fix 27/10: escolher o horário (Manhã/Tarde) num dia ainda não criado dava 404 (`/sessions/null/periodo`);
  agora cria a semana antes e o horário vale no Salvar do modal de tipo.

## Análise do adversário — ajustes de 08/11/2026 (lista do treinador)
- Migration 066: `opponent_analysis_media.tipo` aceita `'foto'` (por seção, legenda em `titulo`, até 30). A foto é reduzida
  no envio (1920 px, JPEG 82, via `resizeInWorker`); sai no PDF E no PowerPoint (`slideFotos`, 2 por slide, depois da seção).
  Apps convertem para JPEG antes (HEIC).
- Vídeo da análise é COMPRIMIDO depois do upload (`src/services/analiseMidiaOtimizar.js`: fila, ffmpeg nice, ≤1280 px,
  CRF 28, AAC 96k; só troca se ficar menor) — PowerPoint de 100+ MB não ia por WhatsApp. Os 3 vídeos antigos (jogo
  d5e73b43) foram comprimidos; originais em /root/arquivados/tactiplan-videos-analise-originais-20261108.
- `normalizar`: `capa.jogos` (jogos analisados, lista na capa) e `pontos.solucoes` (como anular os pontos positivos; coluna
  amarela no slide). Transições = "Transição defensiva · ao perder" / "Transição ofensiva · ao roubar".
- Fix: Horário/Local/Apresentação do jogo NUNCA gravavam pelo web (`gameService.saveAllMatchData` não repassava as chaves).

## Análise do jogo em VÍDEO — Fase 1 (03/11/2026, estudo SCT360)
- Migration 065: `video_tags` (tags do CLUBE; sem linhas = `TAGS_PADRAO` do código), `match_video_clips` (lance: tag
  nome/cor, equipe nosso|adversario, athlete_id OU adv_numero/adv_nome, inicio_ms/fim_ms, observacao, lancado) e
  `match_video_meta` (arquivo_nome, duracao_ms, inicio1_ms, inicio2_ms). O ARQUIVO DE VÍDEO NUNCA SOBE: fica no
  computador (object URL); ao reabrir o treinador escolhe o mesmo arquivo.
- `src/services/analiseVideo.js`: `normalizarLance/Tags/Meta` (portas de entrada), `minutoDoJogo` (tempo do vídeo →
  minuto pelos marcos; 2º tempo começa em duração/2+1) e `scout` (por tag, nosso×adv, atleta×tag, faixas de 15 min).
  `frontend/src/lib/analiseVideo.js` é CÓPIA de minutoDoJogo+scout (teste de paridade em tests/analise-video.test.js).
- Rotas `/api/video-analise/:sessionId` (GET; PUT meta; POST/PATCH/DELETE lances; PUT tags do clube). games:view/edit.
  O GET traz os jogadores do adversário da provável escalação da Análise do adversário.
- Web: botão "Análise de vídeo" no cabeçalho do modal do jogo → `VideoAnalysisModal.jsx` (vídeo + linha do tempo,
  campo com a escalação, teclas 1–9 começam/terminam o lance, lista editável, aba Scout + CSV). "Lançar no jogo":
  tag que começa com "Gol" (nosso → goal_scored, adversário → goal_conceded) ou "Cartão"/"amarelo"/"vermelho" (nosso)
  vira evento no estado do modal do jogo (grava no Salvar do jogo); exige o marco do tempo para saber o minuto.
- Próximas fases (estudo /var/www/arquivos/Estudo_SCT360_TactiPlan.pdf): 2 scout nas Estatísticas/relatórios;
  3 desenhos (holofote, seta, zona…) e cortes em vídeo; 4 presença do treino; 5 app.

## Estilos do app + Início nova (11/11/2026)
- Menu "Aparência" no topo (`components/layout/MenuAparencia.jsx`, no lugar da lua/sol): Claro/Escuro + ESTILO
  (`lib/estilos.js`): Clássico (o de antes), Quadro tático (quadro branco, Kalam nos títulos, Hanken no texto, moldura
  de alumínio), Gramado (verde de campo, cantos 14px) e Placar (contraste alto, Barlow Condensed em caixa alta).
  Por aparelho (localStorage `estilo`). `ThemeContext` expõe `estilo`, `setEstilo`, `estiloTokens`; põe `data-estilo` no
  <html> e as variáveis `--fonte-titulo/--peso-titulo/--caixa-titulo/--fonte-texto/--raio/--cor-primaria` (regras em index.css:
  h1/h2 fora do Clássico usam a fonte do estilo). `resolveThemeColors(tema, branding, estilo)`: fora do Clássico o estilo manda
  nas superfícies e do branding do clube vale só a primária. Fontes empacotadas (@fontsource kalam/hanken-grotesk/barlow-condensed).
- Início (`HomePage.jsx`) = mistura da Prancheta com o Vestiário (estudo em /var/www/arquivos/Estudo_Inicio_TactiPlan.pdf):
  capa com escudo (logo do clube ou escudo desenhado com as cores/sigla) e saudação, fundo pelo estilo (`tokens.capa`:
  clube | quadro | gramado | placar); QUADRO DA SEMANA (7 dias, ímã por atividade na cor do pilar `COR_PILAR`, total do dia,
  jogo/folga; clique abre o dia); Treino de hoje; Próximo jogo (campo com a formação, dias, treinos antes, Análise); Plantel
  (prontos × DM, um ímã por atleta); atalhos ilustrados (etiquetas no Quadro tático, placas no Placar).
- `GET /api/home/dashboard` agora traz `semana` (dias da semana atual → períodos → atividades {titulo, bloco, minutos, pilar})
  e o próximo jogo com horário/local/apresentação/mando/formação. `?semanaDe=AAAA-MM-DD` mostra outra semana (prévia/teste;
  na tela: `#/home?semanaDe=…`).
- 12/11: Início CABE NA TELA no computador (`Layout` trata `/home` como viewport fixo; itens por dia/cartão pela altura da
  janela). Composição: UM quadro (cabeçalho/capa + semana + legenda e atalhos no pé) e embaixo 3 cartões. No Quadro tático é
  o quadro branco do modelo A: moldura de alumínio, calha com pincéis e apagador, "Semana N" a pincel, aviso do jogo em
  vermelho, etiquetas de atalho; os cartões viram folhas presas por ímã.
- Primária ilegível (contraste < 3:1 com fundo/superfície, ex. #24eb45 do Uberlândia no claro) é escurecida/clareada na tela
  por `legivelSobre` em `resolveThemeColors` (o branding salvo não muda).
- 12/11: PROGRAMAÇÃO no Quadro tático = quadro branco (moldura, calha, dias a pincel, colunas/linhas tracejadas, ímã do pilar
  antes do conteúdo, "+ a planejar", JOGO! em vermelho, total a pincel). Feito por CLASSES (tp-quadro-wrap, tp-grade, tp-dia-col,
  tp-dia-cab, tp-periodo, tp-bloco, tp-bloco-nome, tp-vazio, tp-ima, tp-total, tp-jogo, tp-folga…) no TrainingPage + regras
  `html[data-estilo="prancheta"] …` no index.css (variáveis --tp-* vindas do ThemeContext). Outros estilos: sem mudança.
- 12/11 (tarde): letra de pincel = Caveat (fonte 'Pincel' no index.css, size-adjust 118%; a Kalam parecia infantil).
  Programação também no GRAMADO (semana sobre o campo: faixas de grama, dias em placas brancas, atividades como cartões,
  hoje em amarelo, total em pílula) e no PLACAR (painel preto com pontinhos de LED, dias em letra de placar com a cor do
  clube embaixo, totais âmbar, JOGO em vermelho). Clássico sem mudança. Mesmas classes tp-*.
- Ainda não: as demais telas (lá o estilo muda cores, fundo e títulos); apps nativos.

## Plantel: campograma + posições (12/11/2026)
- Plantel ganhou a aba CAMPOGRAMA (`components/plantel/Campograma.jsx`): elenco desenhado no campo, cada atleta (foto/
  iniciais, número, nome) empilhado no lugar da posição; DM em vermelho (opção de esconder); deitado no computador, em pé
  no celular; segue o estilo (quadro a pincel no Quadro tático, painel no Placar). Clique abre a ficha.
- Posições: VOL agora é "1º Volante" e entrou VOL2 "2º Volante" (setor meio; ordem igual à do VOL). Web, relatórios
  (positionSector), formation.js, apps (Elenco.kt/.swift) e paridade t3.json atualizados.
- Migration 067: `athletes.lado_preferido` ('direita'|'esquerda'|'ambos'); a ficha pergunta para ZAG ("Joga por qual
  lado?"), a lista mostra "ZAG · D". PUT só mexe no campo quando a chave vem (app antigo não apaga). No campograma os
  zagueiros se dividem por lado.
- PDF do plantel: 1ª página = CAMPOGRAMA (campo em pé, `src/reports/campograma.js` + `campograma()` em templates/plantel.js;
  zagueiros por lado, DM em vermelho, fotos); a lista por grupo começa na página 2. Teste: tests/campograma.test.js.
- RELATÓRIO DO CLUBE (12/11): nova página 2 "Temporada" = Minutos por semana (weeksChart do treino, `altura` 28mm) +
  "Elenco em campo" (campograma 96×148mm + coluna Destaques: artilharia, assistências, mais minutos top 3 via
  `B.buildClubHighlights`, e o DM atual de athlete_injuries). Campograma do PDF virou componente `templates/campograma.js`.
  ⚠️ Paginador mede cada bloco ao entrar na página: o <style> do bloco tem de ficar DENTRO dele (senão o bloco mede
  sem estilo, parece enorme e pula de página).
- Relatórios: `teamPalette` escurece cor do clube clara demais até 3:1 no branco (#24eb45 → #18A330, igual à tela; amarelo
  vira dourado). Gráfico "Minutos por semana" mostra os minutos SEMPRE (antes sumiam com 10+ semanas; 25+ = em pé).

## Transição: atleta e treino (12/11/2026)
- ATLETA em transição = grupo "Transição" (já existia). Início: "prontos para jogar" = total − DM − transição; legenda
  "N disponíveis · N em transição · N no DM" (ímãs verde/amarelo/vermelho). DM = grupo DM, "Lesionado" ou lesão aberta.
- TREINO DE TRANSIÇÃO: migration 068 `training_sessions.treino_transicao` (só vale em treino). Janela do tipo do dia:
  "Treino de transição" (caixa) e, ao adicionar período, o chip "Treino de transição". PUT /sessions/:id/type e
  POST /sessions/:id/periodos aceitam `treino_transicao` (sem a chave, o PUT mantém; outro tipo zera).
- Fica FORA das estatísticas do grupo (como a avaliação: statsData filtra; getPeriodSessions devolve 0 min) e fora do total do
  dia (lib/periodos `minutosDaSessao`, Início, PDF da semana). Aparece: Programação ("Tarde · Transição", linha amarela
  `.tp-transicao`), Início (etiqueta amarela no quadro), PDFs ("· Transição"). App nativo ainda não conhece o campo.

## Análise do adversário — exportação compacta (17/11/2026)
- `analiseDeck.js`: análise individual 3 jogadores por página (grupos empilhados); bolas paradas ofensivas + defensivas viram
  1 página "Bolas paradas" e pontos + observações finais viram "Conclusão" quando as duas cabem (estimativa `alturaBullets`/
  `altBp*`/`altPontos`/`altFinal`) e a 1ª não tem foto/vídeo próprio. Cartões com a altura do conteúdo (`alturaCartoes`).
  Exemplo da paridade: 14 → 11 páginas (PDF e PowerPoint iguais). Teste em tests/analise-adversario.test.js.

## Lista do treinador de 21/11/2026
- Blocos: "Aquecimento" → **Ativação** e "Complementos" → **Treino de goleiro** (BLOCK_NAMES no servidor, microcycleService no web,
  NOMES_BLOCOS nos apps; migration 069 renomeou os 540 blocos gravados).
- Estatísticas: só períodos de TREINO contam (jogo/descanso guardavam um bloco vazio que inflava "Atividades") e atividade
  vazia (sem título, conteúdo, minutos e descrição) não conta.
- Início: DM mostra TODOS os nomes (etiquetas; motivo no title). Plantel abre no Campograma (1ª aba).
- Convite: `GET /api/invites/:token` traz `tem_conta`; sem conta, a página do convite pede nome + senha, cria a conta,
  aceita e entra no clube. api.js agora repassa `error` do servidor em 4xx/5xx genéricos (antes "HTTP 400").
- Fotos da FICHA (corrigido 21/11 à noite): a opção "Ao lado de cada bloco" (`posicao: 'blocos'`, padrão do modal desde a
  preferência v3) põe a foto numa coluna à DIREITA do bloco da atividade (`.blk.com-foto`, `--fw` = 40–80 mm pelo "Tamanho"
  50–100%); antes ia abaixo. O layout 'lado' (foto + texto numa página de fotos) foi REMOVIDO. Legenda só se editada.
- PDF da semana = PLANILHA DE PERIODIZAÇÃO no VISUAL DA TELA Programação (22/11: grade CSS `.pg` — cabeçalho verde por dia
  com span dos períodos, faixa "Manhã · Tático", blocos como cartões `.cd` alinhados por linha, jogo/avaliação/descanso em
  cartão grande `.big` com ícone, total em pílula `.tot`) (21/11, escolhida entre 3 alternativas; a grade de 7 colunas com faixas
  Manhã/Tarde sobrepunha texto): linhas = 6 blocos, colunas = cada treino (dia · período, dia com colspan); avaliação/jogo/
  descanso/vazio = coluna cheia; pé com minutos (+goleiro, km). `paginasDeDias` (PESO_MAX 10,5: treino 1,25 · jogo/aval 0,85 ·
  descanso 0,75) continua na página seguinte sem partir dia; resumo por pilar na última. `bandas`/`span` do vm não são mais usados.
- SESSÕES SALVAS (migration 070 `treinos_modelo`): rotas `/api/treinos-modelo` (GET lista com resumo; POST {nome, session_id};
  DELETE; POST /:id/aplicar {session_id, substituir} → 409 TEM_ATIVIDADES). Reusa createActivity/updateActivity de activities.js.
  Programação: janela do dia (clique direito) › "Modelos de treino" (salvar / usar). Catálogo de atividades: seção "Sessões
  salvas" (`components/training/SessoesSalvas.jsx`). Anexos não entram no modelo.
- Blocos (21/11, migration 071): "Preparatório" virou **Atividade 1** e os blocos do meio são Atividade 1–4 → ordem
  Ativação · Atividade 1 · 2 · 3 · 4 · Treino de goleiro (modelos salvos também renomeados).
- **TREINO DE GOLEIRO = PARALELO** (decisão 21/11): o bloco "Treino de goleiro" fica FORA de todas as contas do grupo
  (minutos, sessões, atividades, pilares, predominância do dia, total do dia, linha do tempo da ficha) e é contado à parte.
  Regra única `ehBlocoGoleiro(nome)`: `services/periodos.js` (back), `lib/periodos.js` (`minutosDaSessao` exclui,
  `minutosGoleiro` soma), Kotlin/Swift `ehBlocoGoleiro` no `resumoDoDia` (paridade `avaliacao.json` caso m4).
  Onde aparece: Estatísticas → `stats.goleiros {minutes, sessions, activities, byContent}` (cartão `GoleirosCard`) e PDF de
  treino (seção na pág. 2); Programação "+N′ gol" ao lado do total; Início etiqueta "Goleiros · N'" (`dia.goleiro`);
  PDF da semana "+N' goleiros" no pé do dia; ficha do dia: bloco paralelo, fora do total.
- Contagem "Atividades" (21/11): só Atividade 1–4 — ATIVAÇÃO não conta como atividade (os minutos dela contam), nem o
  goleiro (`ehBlocoAtivacao` em services/periodos.js). Sparkline de atividades deduplicada (a consulta repete por conteúdo).
- SESSÕES SALVAS ganharam página própria `/sessoes-salvas` (`pages/SessoesSalvasPage.jsx`, menu Planejamento): cartão por
  sessão (6 blocos, barra por pilar, minutos sem goleiro), renomear (`PATCH /api/treinos-modelo/:id`), excluir e
  "Usar em um dia" (data → período se houver 2+ treinos → aviso de substituir; cria a semana se não existir).
  Salvar: Programação › clique no dia (resumo) › "Salvar sessão" (`TrainingSummaryModal` `onSalvarSessao`); o botão
  direito no dia segue com salvar/usar. No catálogo de atividades virou só um atalho para a página.
- Uberlândia (21/11): 3 dias (19 tarde, 20, 21 manhã) tinham as atividades nas posições antigas (Atividade 1 vazia depois
  da troca de nomes; o 7x7 de 20/11 caiu em "Treino de goleiro"): subidas 1 posição a pedido do dono (backup antes).
- ESCUDO DO ADVERSÁRIO (21/11): vaga "ESCUDO" ao lado do nome no modal do jogo (`components/training/EscudoAdversario.jsx`,
  grava na hora como mídia 'escudo' da análise). Jogo sem escudo HERDA o último do mesmo adversário (mesmo nome, mesma conta):
  `services/escudoAdversario.js` `escudosDosJogos`, `GET /api/games/:id/escudo`, e `opponent_logo` em cada jogo do
  `GET /api/microcycles`. Programação: dia de jogo mostra os dois escudos, MANDANTE primeiro × visitante
  (`components/training/LogosDoJogo.jsx`; mando 'away' = adversário primeiro; sem imagem = iniciais).
- Início: atalho "Sessões salvas" (2º, depois da Programação).

## Ajustes de 23/11/2026
- Programação, dia de jogo: embaixo dos escudos vai o HORÁRIO (`match_kickoff`, "19h30") em vez de "em casa/fora" (a ordem
  dos escudos já diz o mando).
- Fotos da FICHA: `posicao` = 'esquerda' (PADRÃO, também na visualização da tela e no PDF sem escolha) | 'direita' | 'fim'
  ('blocos' antigo = direita). Esquerda: `.blk.com-foto.esq` (tempo | foto | texto). Modal: preferência v4, botões nessa ordem.
- PDF da SEMANA: sem fotos por padrão (`padrao.ids = []` e sem config = sem fotos); o treinador marca no modal.
- Visual GRAMADO nos PDFs: semana (`.campo` listrado, dias em placas brancas, período tracejado, cartões brancos, descanso/jogo
  tracejados, pílulas) e ficha (`.blocks.campo`: blocos em cartões brancos sobre a grama). Badge da ficha não mostra "0,0 km".
- SESSÕES SALVAS guardam as MÍDIAS: ao salvar, cada anexo da atividade é COPIADO (`uploads/session-files/<uuid>`) para
  `blocos[].atividade.anexos`; ao usar, copia de novo para a atividade do dia (até MAX_FILES_PER_ACTIVITY; desfaz se der erro);
  excluir a sessão apaga as cópias. Sessões salvas antes de 23/11 não têm mídia. Página virou LISTA COMPACTA em largura total
  (`LinhaSessao`: nome/resumo/pilares · faixa com os 6 blocos · Usar; clique abre o detalhe com descrições e miniaturas).
- ARQUIVOS DA SEMANA (migration 072 `training_microcycle_files`): material da comissão ligado ao MICROCICLO (não a atividade);
  NÃO entra em estatísticas/relatórios. Rotas `/api/arquivos-semana` (GET ?week&club_id · POST multipart {week, club_id, file,
  title?} · DELETE /:id), até 30 por semana, 50 MB; aceita também planilha/Word/PowerPoint/CSV (`uploadArquivoSemana`, pasta
  uploads/semana-files). Web: botão "Arquivos da semana (N)" ao lado de Exportar semana → gaveta (`components/training/ArquivosSemana.jsx`).
  App nativo ainda não mostra.
- Sessões salvas mostram o TREINO DE ORIGEM ("Treino de sexta, 20/11 · Manhã"): migration 073 `treinos_modelo.origem_session_id/
  origem_data/origem_periodo`, gravados no POST; as 2 sessões antigas do Uberlândia foram preenchidas casando as atividades bloco a bloco.

## Ajustes de 26/11/2026
- BLOCOS (migration 074): sai a "Atividade 4", entra **Academia** ANTES da Ativação → Academia · Ativação · Atividade 1 · 2 · 3 ·
  Treino de goleiro (BLOCK_NAMES, microcycleService, semana.js ORDEM_BLOCOS, NOMES_BLOCOS dos apps, ABREV das sessões salvas).
  A atividade que estava na Atividade 4 foi ADEQUADA antes de renumerar: Ativação vazia → tudo sobe uma posição (Uberlândia
  20/11: "Abordagem e corridas intermitentes" virou a Ativação); senão sobe até o buraco; sem vaga só na DEMO (apagada) — em
  conta real a migração aborta. Sessões salvas (JSON) com a mesma regra. Academia: minutos contam, mas NÃO entra na contagem
  de "Atividades" (`ehBlocoAtivacao` inclui academia; Início idem).
- Bug: abrir anexo (/uploads) numa aba nova caía na Início — o service worker (workbox navigateFallback) devolvia o index.html.
  `navigateFallbackDenylist: [/uploads, /api, /ota]` no vite.config.js. Quem tem o SW antigo recebe o aviso de nova versão.
- Sessões salvas em ordem do DIA do treino de origem (mais recente primeiro; sem origem = data de criação).
- Início mais leve: cada dia do quadro vira RESUMO (pilar principal, barra dos pilares, nº de atividades, total); "Treino de hoje"
  com 1 linha por atividade; plantel sem a fileira de bolinhas.
- ANEXOS DA SESSÃO (fora das atividades): `training_activity_files` com `activity_id NULL`. `POST /api/files/upload` aceita
  `session_id` sem `activity_id` (até 15 por treino; PATCH também). Uploads de anexo aceitam planilha/Word/PowerPoint/CSV.
  Web: botão "Anexos da sessão (N)" no topo do resumo do dia → gaveta por período (`components/training/AnexosSessao.jsx`).
  Não entram nas estatísticas; as fotos saem no fim da ficha (como "anexo do dia").

## Ajustes de 27/11/2026
- PDF da SEMANA: o canto direito conta SESSÕES (cada período de treino com atividade, sem transição), como nas Estatísticas:
  "6 sessões · 4 dias · 1 jogo" (antes contava dias como "treinos" e deu 4 numa semana de 6 sessões).
- Início SEM o cartão "Próximo jogo" (2 cartões: Hoje + Plantel). O jogo aparece no quadro da semana (JOGO!) e, no dia, no
  "Hoje" ("Dia de jogo contra X, 17h00 · local" + "Abrir o jogo", que abre o modal do jogo). `CartaoJogo` ficou sem uso.


## App nativo: paridade com o web (27/11/2026) — antes da 1ª versão oficial
Spec única: `native/PARIDADE-27-11.md`. Android e iOS (Kit + telas) ganharam:
- TREINO DE TRANSIÇÃO: `Dia.transicao` (`treino_transicao`, só em treino) fora do total, da divisão "90+60", dos pilares e do
  goleiro; linha "Manhã · Transição"; interruptor no Dia (PUT /sessions/:id/type com `treino_transicao`).
- "Atividades" sem Academia/Ativação/Aquecimento nem goleiro (`ehBlocoAtivacao`); `minutosGoleiro` e "+N′ gol" no dia.
- SESSÕES SALVAS (Mais › Treino; Dia › menu "Salvar sessão"/"Usar sessão salva"; 409 TEM_ATIVIDADES → confirmar substituir),
  ANEXOS DA SESSÃO (cartão depois dos blocos; PDF/planilha/Word/PowerPoint/CSV), ARQUIVOS DA SEMANA (clipe na barra da Semana).
- Fotos da ficha: esquerda (padrão) | direita | fim ("blocos" antigo = direita); chave de preferência v2.
- Escudos do jogo na Semana/Dia (mandante primeiro, `opponent_logo`/`match_location`/`match_kickoff`, "19h30").
- Estatísticas › Treino: cartão do treino de goleiro (`goleiros`). Elenco: lado do zagueiro ("ZAG · D/E") e aba Campograma.
- Mais › Conta › "Excluir minha conta" (DELETE /api/auth/me; 401 "Senha incorreta" NÃO derruba a sessão) — exigência da Apple.
- Paridade: `native/paridade/avaliacao.json` (casos de transição) e `campograma.json` (gerar-campograma.js, do
  reports/campograma.js); `backend-node/tests/paridade-app-27-11.test.js` falha se ficarem velhos.
- Testes: Android 231, Kit iOS 227. As telas SwiftUI só passaram em `swiftc -parse` → 1º build real no Codemagic.

## Ajustes de 28/11/2026
- LINK nos ANEXOS DA SESSÃO (YouTube, Drive, planilha online): `POST /api/files/link {session_id, url, title?}` grava em
  `training_activity_files` SEM arquivo (`file_path` NULL, `url` = o link, `mime_type` = 'text/uri-list', `file_name` = domínio).
  Valida http(s) com domínio (sem esquema = https; `linkValido` exportado de routes/files.js). Conta no limite de 15 da sessão;
  não entra em estatísticas nem nas fotos do PDF; excluir pelo DELETE de sempre. Web: botão "Link" na gaveta (AnexosSessao.jsx);
  apps: botão "Link" no cartão Anexos da sessão (abre no navegador do aparelho).

## Ajustes de 02/12/2026
- PLANTEL › Exportar › "Só o campograma (imagem)": PNG IGUAL à tela. Sem biblioteca (instalar html-to-image foi barrado):
  `frontend/src/lib/capturarElemento.js` clona o elemento com os estilos calculados, troca imagens por data URL, EMBUTE as
  @font-face usadas (sem isso o SVG cai numa fonte substituta e corta os nomes) e desenha via <svg><foreignObject> num canvas
  (escala 2). A foto é de uma CÓPIA fora da tela (`Campograma exportar`, 1150 px, deitado) — não depende da janela; usa o
  mesmo filtro de categoria e de DM da tela (`mostrarDmInicial`/`onMostrarDm`). `ExportMenu.extraPdfItems` aceita `icon`.
- SESSÕES SALVAS com PASTAS (migration 075 `treinos_modelo_pastas` + `treinos_modelo.pasta_id` ON DELETE SET NULL; nome único
  por conta sem diferenciar maiúsculas → 409). Rotas `/api/treinos-modelo/pastas` (GET com nº de sessões · POST {nome} · PATCH
  /:id {nome} · DELETE /:id — as sessões vão para "Sem pasta"); POST /api/treinos-modelo e PATCH /:id aceitam `pasta_id`
  (PATCH agora só mexe nas chaves que vierem). Web: coluna "Pastas" (Todas · Sem pasta · pastas, criar/renomear/excluir;
  faixa rolável no celular; última pasta lembrada em localStorage `tp.sessoes.pasta`), ícone de pasta em cada sessão (select
  transparente por cima) e campo "Pasta" ao salvar no resumo do dia. Apps (02/12, mesma noite): pastas também no Android (faixa de
  filtro + "Pastas" na barra, seletor no detalhe e no Salvar sessão) e no iOS (FlowChips + PastasFolha, "Mover para pasta" no ⋯, pergunta
  "Guardar numa pasta?" depois de salvar). PrivacyInfo.xcprivacy completo (fotos/vídeos, outro conteúdo, ID do usuário, falhas).
  1ª versão oficial: AAB vc12; iOS pelo Codemagic (guia /var/www/arquivos/TactiPlan-App-Store-passo-a-passo.pdf).

## Ajustes de 07/12/2026
- SESSÃO DO WEB RENOVADA COM O USO (caso do Lauro: o JWT de 7 dias vencia, o site mostrava "sem permissão para editar
  treinos" e ele achou que a conta tinha vencido/estava cobrando — a conta dele é Cortesia vitalícia e estava normal).
  `middleware/auth.js` `renovarSessaoWeb`: JWT do web com mais de 1 dia → cabeçalho `X-Novo-Token` (7 dias novos, mesmo `lg`);
  `api.js` troca o `auth_token` guardado. Teto `SESSAO_MAX_DIAS` (60) desde o login real (`lg` gravado no generateToken; token
  antigo sem `lg` conta do `iat`). Token com `scope` (admin 12h) nunca renova. CORS expõe o cabeçalho. Teste: tests/sessao-renovada.test.js.
- 401 de sessão vencida leva a `/#/login?sessao=expirada&redirect=…`; a tela de entrar explica ("Sua sessão terminou por
  segurança… sua conta e seus dados estão normais").
