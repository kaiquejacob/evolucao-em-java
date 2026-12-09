# Cliente HTTP do Sistema de Banco

Aplicação de console em Java que usa `HttpClient` para chamar a API do [Sistema de Banco](https://github.com/kaiquejacob/sistema-banco) publicada no Render. Você pode cadastrar contas fictícias, consultar saldo e extrato, depositar, sacar e transferir.

## Como executar

1. Abra esta pasta no IntelliJ IDEA como projeto Maven.
2. Selecione o JDK 25 e execute `ClienteBanco.main()`.
3. Digite uma opção do menu na aba **Run**. Comece pela opção `1` para verificar a API ou pela `2` para cadastrar uma conta fictícia.

A primeira requisição pode levar cerca de 1 minuto se a instância gratuita do Render estiver em repouso. Use apenas dados fictícios e uma senha exclusiva para a demo.

## Roteiro rápido

Cadastre duas contas zeradas. Na primeira, deposite R$ 100, saque R$ 20 e transfira R$ 30 para a segunda. Consulte as contas e os extratos pelo menu. Os saldos esperados são R$ 50 na primeira e R$ 30 na segunda.