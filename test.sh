#!/usr/bin/env bash

echo "Testing /api/v1/books"
for i in {1..6}; do
  curl -s -D - http://localhost:8088/api/v1/books | grep -i "X-Catalog-Node"
done

echo "Testing /api/v2/books"
for i in {1..6}; do
  curl -s -D - http://localhost:8088/api/v2/books | grep -i "X-Catalog-Node"
done