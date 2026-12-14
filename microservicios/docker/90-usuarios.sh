#!/bin/bash
# Un usuario de MySQL por microservicio, con permisos solo sobre su propia base.
for s in usuarios eventos inscripciones; do
  mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "
    CREATE USER IF NOT EXISTS 'ms_$s'@'%' IDENTIFIED BY '$SERVICE_DB_PASSWORD';
    GRANT SELECT, INSERT, UPDATE, DELETE ON db_$s.* TO 'ms_$s'@'%';"
done
