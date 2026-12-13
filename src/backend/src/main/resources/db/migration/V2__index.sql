/*
  Criação dos índices para histórico e ranking no PostgresSQL
  Data última atualização: 10/12/2026
*/

CREATE INDEX idx_user_scores_ranking ON user_scores (total_score DESC, wins DESC);
CREATE INDEX idx_match_players_user_id ON match_players (user_id);
CREATE INDEX idx_rooms_created_by ON rooms (created_by);
