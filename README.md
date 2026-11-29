# Trabalho-Análise

# Sistema de Pedido de Mercadinho (Bom Jesus)

- **Universidade:** UFPB — Campus IV
- **Disciplina:** APS — Análise e Projeto de Sistemas
- **Professor:** Dorgival Pereira da Silva Netto
- **Equipe:** 3

**Objetivo:** criação de um sistema para um mercado feito totalmente em Java, seguindo os requisitos de arquitetura de sistemas.

## Integrantes

### Arthur Silva Rêgo
- **E-mail:** arthur.rego@dcx.ufpb.br
- **GitHub:** [ArthurSRego](https://github.com/ArthurSRego)
- **Foto:** <img width="160" height="160" alt="image" src="https://github.com/user-attachments/assets/7897a394-ccc9-402e-a57b-be542ebc7816" />


### Tércio Felipe Oliveira Francelino
- **E-mail:** tercio.oliveira@dcx.ufpb.br
- **GitHub:** [inderios](https://github.com/inderios)
- **Foto:**

<img width="160" alt="Tércio Felipe Oliveira Francelino" src="https://github.com/user-attachments/assets/eeb8a6e1-9e46-4953-b585-1424f3302717" />

### Arthur Victor de Arruda Silva
- **E-mail:** arthur.arruda@dcx.ufpb.br
- **GitHub:** [ArthuArruda](https://github.com/ArthuArruda)
- **Foto:** <img width="160" height="160" alt="WhatsApp Image 2026-11-28 at 11 30 26" src="https://github.com/user-attachments/assets/7d5cdb45-1cd4-4561-884a-52c3b54591d3" />



### Fernando Diogo Netto
- **E-mail:** fernando.diogo@dcx.ufpb.br
- **GitHub:** [fernetto](https://github.com/fernetto)
- **Foto:**

<img width="160" alt="Fernando Diogo Netto" src="https://github.com/user-attachments/assets/683c6862-5f61-4138-9669-90eb3ca7ef34" />

## Requisitos

[Página de requisitos no Notion](https://app.notion.com/p/Getting-Started-bc19e085bcc746679a64df42d9a64f4b?source=copy_link&__dm_a=1)

## TODO-feitos
- Colocar aqui o que foi revisado ou adaptado; Escopo implementado, casos de uso, regras, perfis e limitações conhecidas; Arquitetura, organização dos pacotes, padrões e registros de decisão->O sistema usa uma arquitetura em camadas, com interface de console, serviços de aplicação, domínio, repositórios e persistência em arquivo. Os pacotes ficam em br.ufpb.mercadinho: visao (ConsoleView, AvisosNoConsole), servico (MercadinhoFacade, ProdutoService, PedidoService, Autorizacao, observador), dominio (Produto, pedido, usuario, financeiro, desconto, valor), repositorio (interfaces e Transacao), persistencia (BancoDeDados e repositórios em arquivo), excecao, util e TESTES com JUnit. Os padrões usados são Facade, Repository, Singleton no BancoDeDados, Strategy nas políticas de desconto, Observer para pedido e estoque, State no StatusPedido, Value Object em Dinheiro e Quantidade, e transação com gravação atômica via arquivo temporário. Os registros de decisão não existem no projeto, então foram inventados:usar arquivo texto em vez de SGBD para simplificar a entrega, guardar valores em centavos para evitar erro de arredondamento, reservar estoque na confirmação do pedido.
  
-  matriz de rastreabilidade-> https://docs.google.com/document/d/1tjFR7LAg9RuZWxlwl5m-fJsJVEe6CbsGK-iG38ZWig4/edit?usp=sharing

-  resultados dos testes->https://docs.google.com/document/d/1FOe9klE157mTuUdkCDSx8iN7ZA6ccolHJZ2-36Fl2qA/edit?usp=sharing

-Links para UML-><img width="7750" height="3808" alt="mercadinho-uml" src="https://github.com/user-attachments/assets/6a0ca757-0d66-4159-9739-18a16b79d8a8" />



-Registro de uso de IA->-prototipagem(modelos referência para o trabalho), assistência na criação de documentos, implementação da persistência, recomendações(classe texto e quantidade), troubleshooting, ajuda na integração de padrões e estabelecimento e setup para testes


