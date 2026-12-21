# KZ Launcher ULTIMATE UPDATE: Fase 1 (auditoria)

Estado real em 21/12/2026. Legenda:
- **Feito**: funciona no código e foi compilado no CI. Não testado no aparelho, salvo onde dito.
- **Parcial**: existe uma parte. O resto da especificação não foi feito.
- **Herdado**: já vinha do Zalith Launcher 2, sem mudança do Kz.
- **Não iniciado**: nada escrito.

| Parte | Estado | O que existe | O que falta |
|---|---|---|---|
| 1. Intelligence Engine | Parcial | Relatório de compatibilidade (tela KZ Graphics Engine): loader, versão do Minecraft, dependências, memória. Temperatura e estado térmico (v90). | Processador e GPU detalhados, recomendações automáticas, histórico, aprendizado. |
| 2. Performance Engine | Parcial | Perfis de renderizador e resolução herdados (Performance 75%, Quality 100%). Presets no mod (distância, partículas, gráficos, entidades). | Resolução dinâmica, gerenciamento de cache e processos, perfis automáticos, por modpack. |
| 3. Mod Manager | Herdado + parcial | Importar, baixar, atualizar e ativar mods (Zalith). Análise de log que aponta mods em conflito (v89). | Mapa visual de conflitos, perfis independentes, clonagem, comparação de listas, backup de mods. |
| 4. Shader Center | Não iniciado | Só a tela de shaders herdada. | Tudo da lista: pré-visualização, presets, scanner de compatibilidade. |
| 5. Version Manager | Herdado | Instâncias, Java por versão, RAM, exportar e importar (Zalith). | Verificação de arquivos e backup/restauração próprios do Kz. |
| 6. Modpack Manager | Herdado | Importar e exportar modpacks de CurseForge, Modrinth, MultiMC e MCBBS. | Comparação, análise de memória por mod, atualização controlada. |
| 7. Diagnostics | Parcial | Leitura do log com regras conhecidas e explicação em português (mods em conflito, dependência faltando, memória, Java, mixin). | Leitor de crash reports, histórico de falhas, comparação entre logs, relatório. |
| KZ One Click Repair | Não iniciado | — | Tudo. |
| 8. Command Center | Parcial | FPS atual, mínimo e médio nos últimos 3 s e memória Java (mod, dentro do jogo). Memória do app (herdado). | CPU, GPU, timeline, comparação entre sessões. |
| 9. Benchmark | Não iniciado | — | Tudo. |
| 10. Touch Studio | Herdado | Editor de controles de toque (Zalith). | Perfis PS4, layouts por versão, importar e exportar do Kz. |
| 11. Marketplace | Herdado | Busca e download em Modrinth. CurseForge só funciona com a chave de API configurada no build (ainda não está). | Chave de API do CurseForge no build, listagem com versões e dependências no Kz. |
| 12. Sistemas exclusivos | Não iniciado | — | Safe Mode, Game Recovery, Crash Predictor, Resource Analyzer e os demais. |
| 13. 20 personagens | Parcial | 20 personagens, tela de mesa 2D, chat com Gemini (com chave) e respostas offline por tema. Contas simples offline (v88). | 30+ perguntas por personagem (feito só para a Senji, 10 perguntas, v90); arte de corpo inteiro; ativar e desativar personagens; personalidade e histórico por personagem. |
| Character Hub | Parcial | Tela de mesa com balão de chat e painel de conversa. | Galeria completa com descrição, notificações, volume de voz, seleção do assistente da tela inicial. |
| 14. KZ AI Assistant | Parcial | Gemini com chave colada pelo usuário. Respostas gerais liberadas (v86). | Recomendar mods e shaders, analisar modpacks, arquitetura para outros provedores. |
| 15. Interface | Parcial | Tema preto e branco com wallpaper, menu lateral, tela de mesa. | Animações configuráveis, pesquisa global, notificações, temas. |
| 16. Personalização | Parcial | Wallpaper, modo só papel de parede, cores de destaque por personagem. | Sons, notificações, atalhos, avatares personalizados. |
| 17. Leveza do launcher | Parcial | Personagens carregados só quando aparecem na tela; logs lidos só até as últimas 4000 linhas. | Descarregamento de módulos opcionais, monitoramento de consumo do próprio launcher. |
| 18. Segurança | Não verificado | Chave do Gemini não é gravada em arquivo nem no código. | Backup antes de alterar, confirmação para operações destrutivas, registro de alterações. |

## Limites reconhecidos
- Nada de "60 FPS" ou número fixo. A especificação pede isso, e não é possível garantir sem testes no aparelho.
- Resolução interna e upscaling temporal não são expostos pelas opções do Minecraft. Só seriam possíveis com mexer no pipeline de renderização, o que não foi testado aqui.
- Descanso térmico: o Kz mostra a temperatura e o estado que o Android informa. Não pausa o jogo sozinho.
- Os personagens com a Gemini dependem do limite diário do plano gratuito.
