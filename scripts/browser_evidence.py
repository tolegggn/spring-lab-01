"""Capture genuine Chromium screenshots and exercise the workshop in the running app."""
from pathlib import Path
import os
import shutil
from playwright.sync_api import sync_playwright, expect

BASE = 'http://127.0.0.1:8080'
OUT = Path('docs/lab10/screenshots')

def login(page, username, password):
    page.goto(BASE + '/login')
    page.locator('#username').fill(username)
    page.locator('#password').fill(password)
    page.get_by_role('button', name='Sign in', exact=True).click()
    expect(page).to_have_url(BASE + '/books')

def run():
    OUT.mkdir(parents=True, exist_ok=True)
    Path('docs/lab11/screenshots').mkdir(parents=True, exist_ok=True)
    with sync_playwright() as p:
        executable = os.environ.get('CHROMIUM_PATH') or shutil.which('chromium') or shutil.which('google-chrome')
        browser = p.chromium.launch(headless=True, **({'executable_path':executable} if executable else {}))
        guest = browser.new_context(viewport={'width':1360,'height':1000})
        page = guest.new_page()
        page.goto(BASE + '/')
        page.screenshot(path=str(OUT/'01-home.png'), full_page=True)
        page.goto(BASE + '/books')
        expect(page).to_have_url(BASE + '/login')
        page.screenshot(path=str(OUT/'02-anonymous-login-redirect.png'), full_page=True)
        login(page,'user','user123')
        expect(page.get_by_role('link',name='Administration',exact=True)).to_have_count(0)
        expect(page.get_by_role('button',name='Add Book',exact=True)).to_have_count(0)
        page.screenshot(path=str(OUT/'03-user-catalogue.png'), full_page=True)
        response = page.goto(BASE + '/admin')
        assert response.status == 403
        expect(page.get_by_role('heading',name='This action is restricted')).to_be_visible()
        page.screenshot(path=str(OUT/'04-user-admin-forbidden.png'), full_page=True)
        admin = browser.new_context(viewport={'width':1360,'height':1000})
        ap = admin.new_page(); login(ap,'admin','admin123')
        expect(ap.get_by_role('link',name='Administration',exact=True)).to_be_visible()
        expect(ap.get_by_role('button',name='Add Book',exact=True)).to_be_visible()
        assert ap.locator('form[action="/books"] input[name="_csrf"]').count() == 1
        ap.screenshot(path=str(OUT/'05-admin-catalogue.png'), full_page=True)
        ap.goto(BASE+'/admin')
        expect(ap.get_by_role('heading',name='Registered users')).to_be_visible()
        ap.screenshot(path=str(OUT/'06-admin-users.png'), full_page=True)
        fresh = browser.new_context(viewport={'width':1360,'height':1000})
        rp=fresh.new_page(); rp.goto(BASE+'/register')
        rp.locator('#username').fill('user')
        rp.locator('#password').fill('reader123')
        rp.locator('#confirmPassword').fill('reader123')
        rp.get_by_role('button',name='Create reader account',exact=True).click()
        expect(rp.get_by_text('This username is already registered')).to_be_visible()
        assert rp.locator('#password').input_value() == ''
        rp.screenshot(path=str(OUT/'07-registration-duplicate.png'), full_page=True)
        rp.goto(BASE+'/lab11')
        rp.locator('#role').select_option('viewer')
        rp.locator('#action').select_option('invoices:update')
        rp.get_by_role('button',name='Evaluate role',exact=True).click()
        expect(rp.locator('#rbac-result')).to_contain_text('DENY')
        rp.get_by_role('button',name='Evaluate attributes',exact=True).click()
        expect(rp.locator('#abac-result')).to_contain_text('ALLOW')
        rp.screenshot(path='docs/lab11/screenshots/01-workshop.png',full_page=True)
        rp.locator('#managed').uncheck()
        rp.get_by_role('button',name='Evaluate attributes',exact=True).click()
        expect(rp.locator('#abac-result')).to_contain_text('DENY')
        rp.locator('section.cards').screenshot(path='docs/lab11/screenshots/02-abac-unmanaged.png')
        # This is psql's actual HTML query output, not a reconstructed table.
        db_html=Path('docs/lab10/database.html').resolve()
        if db_html.exists():
            # Render the captured psql HTML directly; browser file navigation is restricted in Cloud.
            rp.set_content(db_html.read_text())
            rp.screenshot(path=str(OUT/'08-postgresql-hashes.png'),full_page=True)
        browser.close()
    print('PASS: Chromium login, role-aware controls, real 403, registration errors, CSRF field and RBAC/ABAC interactions.')

if __name__ == '__main__': run()
