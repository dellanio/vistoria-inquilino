# Segurança

Não envie laudos, fotos, identificadores de locação ou endereços reais em issues. Relate vulnerabilidades pelo canal privado de segurança do repositório quando habilitado, com um exemplo sintético. Se não houver canal privado, solicite um ao mantenedor sem divulgar o problema publicamente.

O app usa armazenamento privado e desativa backup automático. Não inclui rastreadores, GPS ou permissão de internet no manifesto principal. A conferência do manifesto final mesclado é obrigatória antes de liberar uma versão. O dispositivo deve ter bloqueio de tela e atualizações de segurança.

O hash de cada original é calculado com SHA-256 e conferido na exportação. Se alguém puder substituir o original e o hash, esse mecanismo isolado não permite detectar a substituição. Guarde cópias independentes de versões importantes. Relógio local não é carimbo de tempo qualificado.

Dependências e ações de CI possuem versões ou referências fixas. Revise atualizações, histórico de segredos, inventário de licenças, assinatura e proteções da branch antes da publicação. Nunca envie chaves de assinatura, credenciais, capturas reais de terceiros ou binários no Git.
