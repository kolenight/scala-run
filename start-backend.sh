#!/bin/bash

# Скрипт для запуска бэкенда ScalaRun

echo "🚀 Запуск ScalaRun Backend..."

# Проверяем, запущен ли PostgreSQL
if ! docker ps | grep -q scalarun-db; then
    echo "📦 Запускаем PostgreSQL через Docker Compose..."
    docker-compose up -d postgres
    echo "⏳ Ждём 5 секунд, пока PostgreSQL запустится..."
    sleep 5
else
    echo "✅ PostgreSQL уже запущен"
fi

# Запускаем бэкенд
echo "🔧 Запускаем Ktor Backend сервер..."
cd backend
./gradlew run
