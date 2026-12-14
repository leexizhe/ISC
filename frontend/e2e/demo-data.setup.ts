import { execFileSync } from 'node:child_process'
import { test as setup } from '@playwright/test'

// The backend has created the schema by now (Playwright waits for its health check), so load the demo data into the
// e2e database: the same script, through the same mount, as the demo-data service in docker-compose.yml.
setup('load the demo data', () => {
  execFileSync(
    'docker',
    [
      'compose',
      '-f',
      '../docker-compose.yml',
      '--profile',
      'e2e',
      'exec',
      '-T',
      'mysql-e2e',
      'sh',
      '-c',
      'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u"$MYSQL_USER" "$MYSQL_DATABASE" < /demo/demo-data.sql',
    ],
    { stdio: 'inherit' },
  )
})
