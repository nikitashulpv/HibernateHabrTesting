# HibernateHabr - Лабораторная работа №5

Цель: познакомиться с принципами построения пирамиды
тестирования для многослойных Java-приложений, научиться изолировать
бизнес-логику от внешних зависимостей с помощью Mock-объектов
(Mockito) и проводить интеграционное тестирование слоя взаимодействия
с реляционной базой данных через Hibernate ORM с использованием
встраиваемой СУБД H2

## 1. Зависимости
- JUnit 5 (junit-jupiter)
- Mockito (mockito-junit-jupiter)
- H2 Database
- Hibernate ORM
- Log4j 2
- Lombok
- Jsoup

## 2. Структура проекта
Основной код:
- dto - ParsedPublicationDto
- entity - сущности Hibernate
- mapper - PublicationMapper, преобразует DTO в сущности
- parser - HabrParser, MockHabrParser, RealHabrParser
- repository - BaseRepository, AuthorRepository, CategoryRepository, PublicationRepository
- scheduler - SyncScheduler
- service - HabrSyncService
- Main.java

Тесты:
- integration/HabrSyncIntegrationTest - интеграционные тесты на H2
- mapper/ArticleMapperTest - unit-тесты маппера
- service/HabrSyncServiceTest - unit-тесты сервиса (Mockito)
- scheduler/SyncSchedulerTest - тесты планировщика

Ресурсы:
- src/main/resources/hibernate.cfg.xml - конфиг Hibernate для основного приложения
- src/main/resources/log4j2.xml - настройки логирования
- src/test/resources/hibernate.cfg.xml - конфиг для интеграционных тестов

## 3. Оценка покрытия
Отчёт: target/site/jacoco/index.html или в resources (Покрытие.jpg)
### Вывод
Основная логика (mapper, service, scheduler) покрыта на 50–100%