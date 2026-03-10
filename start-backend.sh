#!/bin/bash

# Скрипт для запуска бэкенда RunSocial

echo "🚀 Запуск RunSocial Backend..."

# Проверяем, запущен ли PostgreSQL
if ! docker ps | grep -q runsocial-db; then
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
