# 🍯 Mystic River Honey
### Sistema Web de Gestão para Apicultura e Comercialização de Mel

**Projeto de Atividade Extensionista II**  
**Curso:** Análise e Desenvolvimento de Sistemas  
**Instituição:** Centro Universitário Internacional UNINTER  
**Desenvolvedor:** Wellington Ferreira  

---

1. Sobre o Projeto

O **Mystic River Honey** é um sistema web desenvolvido para auxiliar na organização e no gerenciamento das atividades de uma pequena operação de apicultura e comercialização de mel.

O projeto surgiu da necessidade de centralizar informações relacionadas à produção, vendas, clientes, despesas, estoque e resultados financeiros.

A aplicação foi desenvolvida como parte da **Atividade Extensionista II** do curso de Análise e Desenvolvimento de Sistemas da UNINTER.

Seu objetivo é aplicar meus conhecimentos adquiridos durante a formação acadêmica na solução de uma necessidade real.

---

2. Objetivos

### Objetivo Geral

Desenvolver uma aplicação web que facilite o registro, a organização e a consulta de informações relacionadas à produção e comercialização de mel.

### Objetivos Específicos

- Centralizar o cadastro de clientes.
- Registrar vendas e gerar recibos.
- Controlar produtos e quantidades disponíveis.
- Registrar produção e compras de mel.
- Organizar despesas operacionais.
- Controlar embalagens e materiais.
- Registrar horas de trabalho.
- Consultar informações por temporada.
- Disponibilizar indicadores e relatórios gerenciais.

---

3. Tecnologias Utilizadas


Java 21:  Linguagem de programação.
Spring Boot: Desenvolvimento da aplicação
Spring MVC: Controle das requisições web 
Spring Data JPA: Persistência de dados
Spring Security: Autenticação e proteção das páginas
Thymeleaf: Renderização das páginas HTML
MySQL: Armazenamento dos dados
Maven: Gerenciamento das dependências
HTML e CSS: Estrutura e apresentação visual
| Apache PDFBox: Geração de documentos PDF

---

4. Funcionalidades

##Gerenciamento de Clientes

- Cadastro de novos clientes.
- Consulta de clientes ativos e inativos.
- Edição de informações cadastrais.
- Inativação e reativação de clientes.
- Exportação de lista de clientes em PDF.

## Vendas

- Registro de vendas.
- Associação das vendas aos clientes.
- Controle dos produtos vendidos.
- Atualização das quantidades disponíveis.
- Emissão de recibos em PDF.

##Produção de Mel

- Registro de produção de Light Honey e Dark Honey.
- Organização da produção por temporada.
- Consulta de informações históricas.
- Resumo das quantidades produzidas e compradas.

As produções históricas de 2024 e 2025 são registradas para consulta e não movimentam o estoque atual.

## Produtos e Estoque

- Controle das quantidades disponíveis de mel.
- Gerenciamento de produtos.
- Controle de embalagens e materiais.
- Registro de movimentações relacionadas às operações do sistema.

## Despesas e Compras

- Cadastro de despesas.
- Registro de compras de mel.
- Organização dos registros por temporada.
- Consulta de informações financeiras.

## Registro de Trabalho

- Cadastro de horas de trabalho.
- Organização dos registros por temporada.
- Consulta das atividades registradas.

As horas de trabalho são registradas separadamente das despesas financeiras.

## Dashboard e Relatórios

- Indicadores de estoque disponível.
- Quantidade de mel vendido.
- Receita da temporada.
- Resultado financeiro.
- Gráficos mensais.
- Relatórios financeiros e operacionais.

## Autenticação

- Página de login.
- Proteção das páginas internas.
- Encerramento de sessão por logout.
- Credenciais configuradas externamente.

---

## 5. Organização do Projeto

A aplicação utiliza uma organização em camadas.

```text
src/
└── main/
    ├── java/
    │   └── com/
    │       └── mysticriverhoney/
    │           ├── config/
    │           ├── controller/
    │           ├── dto/
    │           ├── entity/
    │           ├── repository/
    │           └── service/
    │
    └── resources/
        ├── static/
        └── templates/
```

### Responsabilidade dos Pacotes

**Controller:** recebe as requisições e direciona as páginas.

**Service:** implementa as regras de negócio.

**Repository:** realiza operações de acesso ao banco de dados.

**Entity:** representa as entidades utilizadas na persistência.

**DTO:** auxilia na transferência de informações entre componentes.

**Config:** reúne configurações da aplicação.

Os arquivos HTML ficam em `templates`, enquanto CSS e imagens ficam em `static`.

---

## 6. Banco de Dados

O sistema utiliza **MySQL** para armazenar as informações.

O banco de dados deve ser configurado antes da execução da aplicação.

## Configuração local

A aplicação utiliza propriedades do Spring Boot para definir:

- Endereço de conexão.
- Usuário do MySQL.
- Senha do MySQL.
- Configurações do Hibernate.

As credenciais reais devem permanecer fora do repositório público.

### Preservação dos Dados

O sistema foi desenvolvido para manter os registros associados às respectivas temporadas.


---

##  7. Execução Local

## Pré-requisitos

- Java 21.
- MySQL.
- Maven ou Maven Wrapper.
- Banco de dados configurado.

## Configuração

Crie um arquivo local:

`src/main/resources/application.properties`

Exemplo de configuração:

```properties
spring.application.name=mystic-river-honey

spring.datasource.url=jdbc:mysql://localhost:3306/SEU_BANCO
spring.datasource.username=SEU_USUARIO
spring.datasource.password=SUA_SENHA

spring.jpa.hibernate.ddl-auto=none

server.port=8081

spring.jpa.hibernate.naming.physical-strategy=org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl

mystic.security.username=${MYSTIC_USERNAME}
mystic.security.password=${MYSTIC_PASSWORD}
```

Configure as variáveis de ambiente `MYSTIC_USERNAME` e `MYSTIC_PASSWORD` antes de iniciar a aplicação.

> **Atenção:** `ddl-auto=none` não cria as tabelas automaticamente. É necessário utilizar um banco com a estrutura compatível com as entidades do projeto.

### Inicialização

Na pasta principal do projeto, execute:

```bash
./mvnw spring-boot:run
```

Após a inicialização, acesse:

`http://localhost:8081`

---

##  8. As principais telas do sistema incluem:

- Dashboard.
- Customers.
- Seasons.
- Production.
- Sales.
- Expenses.
- Products.
- Inventory.
- Reports.

Capturas de tela poderão ser incluídas na pasta:

`docs/screenshots/`

As imagens destinadas à publicação devem preservar a privacidade dos clientes e demais informações pessoais.

---

##  9. Aplicação Prática e Impacto Extensionista

O Mystic River Honey foi desenvolvido considerando as necessidades de organização de uma atividade real de apicultura e comercialização de mel.

Durante o desenvolvimento, foram realizadas verificações das funcionalidades e ajustes conforme as necessidades identificadas.

O sistema também foi utilizado para registrar informações operacionais e gerar documentos relacionados às atividades do negócio.

A experiência permitiu relacionar os conhecimentos acadêmicos com situações práticas, incluindo:

- Levantamento de necessidades.
- Desenvolvimento de funcionalidades.
- Organização de informações.
- Testes e correções.
- Aplicação de conhecimentos de banco de dados.
- Comunicação com o usuário beneficiado.

---

##  10. Aprendizados

O desenvolvimento do Mystic River Honey proporcionou experiência prática com:

- Programação orientada a objetos.
- Desenvolvimento web com Java.
- Arquitetura em camadas.
- Persistência de dados.
- Consultas e relacionamentos.
- Autenticação de usuários.
- Geração de documentos PDF.
- Organização de código.
- Testes e manutenção de funcionalidades.

O projeto também demonstrou a importância de desenvolver soluções considerando as necessidades reais dos usuários.

---

##  11. Considerações Finais

O Mystic River Honey representa a aplicação prática de conhecimentos adquiridos durante o curso de Análise e Desenvolvimento de Sistemas.

O sistema foi desenvolvido para auxiliar na organização de informações relacionadas à produção e comercialização de mel, oferecendo funcionalidades de cadastro, consulta, controle e geração de relatórios.

Além da experiência acadêmica, o projeto proporcionou contato com necessidades reais de gestão e poderá continuar sendo utilizado e aprimorado conforme a evolução das atividades do negócio.

---

## 👨‍💻 Autor

**Wellington Ferreira**  
Análise e Desenvolvimento de Sistemas  
Centro Universitário Internacional UNINTER  

**Projeto desenvolvido como parte da Atividade Extensionista II.**

---

*© Mystic River Honey Management System*