"""Check that deployment checkout preserves the live Caddy configuration."""

import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
WORKFLOW = (ROOT / '.github/workflows/ci.yml').read_text()


class DeployCaddyTests(unittest.TestCase):
    def test_checkout_keeps_local_production_changes(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            production = root / 'shopflow'
            remote = root / 'remote.git'
            subprocess.run(['git', 'init', '--bare', str(remote)], check=True, capture_output=True)
            subprocess.run(['git', 'init', '-b', 'main', str(production)], check=True, capture_output=True)
            def git(*args):
                return subprocess.run(['git', '-C', str(production), *args],
                                      check=True, capture_output=True, text=True)
            git('config', 'user.name', 'Test')
            git('config', 'user.email', 'test@example.invalid')
            (production / 'frontend').mkdir()
            caddy = production / 'frontend/Caddyfile'
            compose = production / 'docker-compose.prod.yml'
            caddy.write_text('tracked caddy\n')
            compose.write_text('tracked compose\n')
            git('add', '.')
            git('commit', '-m', 'initial')
            git('remote', 'add', 'origin', str(remote))
            git('push', '-u', 'origin', 'main')
            (production / '.env').write_text('test\n')
            caddy.write_text('live caddy\n')
            compose.write_text('live compose\n')
            start = WORKFLOW.index('          test -f .env\n')
            end = WORKFLOW.index('          if docker compose ', start)
            commands = '\n'.join(line[10:] for line in WORKFLOW[start:end].splitlines())
            commands = commands.replace('/opt/shopflow/release', str(production / 'release'))
            root.chmod(0o555)
            try:
                for _ in range(2):
                    subprocess.run(['bash', '-eu'], input=commands, cwd=production,
                                   text=True, check=True, capture_output=True)
            finally:
                root.chmod(0o700)
            self.assertEqual(caddy.read_text(), 'live caddy\n')
            self.assertEqual(compose.read_text(), 'live compose\n')
            self.assertEqual((production / 'release/frontend/Caddyfile').read_text(),
                             'tracked caddy\n')

    def test_compose_mounts_live_caddy_in_existing_project(self):
        env = os.environ.copy()
        required = re.findall(r'\$\{([A-Z_0-9]+):\?', (ROOT / 'docker-compose.prod.yml').read_text())
        env.update({name: 'test' for name in required})
        result = subprocess.run(
            ['docker', 'compose', '-p', 'shopflow', '-f', str(ROOT / 'docker-compose.prod.yml'),
             '-f', str(ROOT / 'docker-compose.caddy-production.yml'), 'config', '--format', 'json'],
            env=env, text=True, capture_output=True, check=True)
        compose = json.loads(result.stdout)
        mounts = compose['services']['frontend']['volumes']
        self.assertTrue(any(mount['source'] == '/opt/shopflow/frontend/Caddyfile'
                            and mount['target'] == '/etc/caddy/Caddyfile'
                            and mount['read_only'] for mount in mounts))
        self.assertEqual(compose['name'], 'shopflow')


if __name__ == '__main__':
    unittest.main(verbosity=2)
