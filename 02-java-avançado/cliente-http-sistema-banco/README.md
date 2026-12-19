# Cliente HTTP do Sistema de Banco

Aplicação de console que usa o `HttpClient` nativo do Java para acessar a API do Sistema de Banco no Render. O menu permite cadastrar e gerenciar contas fictícias, consultar saldo e extrato, depositar, sacar e transferir. As operações da conta usam HTTP Basic com CPF e senha. [Código da API](https://github.com/kaiquejacob/sistema-banco)

## Como executar

1. Abra esta pasta no IntelliJ IDEA como projeto Maven.
2. Selecione o JDK 25 e execute `ClienteBanco.main()`.
3. Digite uma opção do menu na aba **Run**. Comece pela opção `1` para verificar a API ou pela `2` para cadastrar uma conta fictícia.

A primeira requisição pode levar cerca de 1 minuto se a instância gratuita do Render estiver em repouso. Use apenas dados fictícios e uma senha exclusiva para a demo.

## Gerenciar a conta

- **4 — Atualizar meus dados cadastrais** (`PATCH /contas/me`). Informe pelo menos um novo dado entre nome do titular, e-mail e CEP. Deixe em branco os campos que deseja manter.
- **5 — Alterar minha senha** (`PATCH /contas/me/senha`). Informe a senha atual e a nova, com 8 a 64 caracteres e até 72 bytes em UTF-8. Use a nova senha nas próximas operações.
- **10 — Encerrar minha conta** (`DELETE /contas/me`). A conta precisa ter saldo zero. Digite `SIM` e confirme a senha atual. O encerramento revoga o acesso e mantém o CPF reservado.

As três operações retornam `HTTP 204` em caso de sucesso. O cliente exibe o status e os detalhes de erro enviados pela API.

## Roteiro rápido

Cadastre duas contas zeradas. Na primeira, deposite R$ 100, saque R$ 20 e transfira R$ 30 para a segunda. Consulte as contas e os extratos pelo menu. Os saldos esperados são R$ 50 na primeira e R$ 30 na segunda.
