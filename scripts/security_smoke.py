"""Real HTTP/session/CSRF checks for the local lab instance. Synthetic accounts only."""
import json
import re
import uuid
from html.parser import HTMLParser
from http.cookiejar import CookieJar
from pathlib import Path
from urllib.error import HTTPError
from urllib.parse import urlencode
from urllib.request import build_opener, HTTPCookieProcessor, HTTPRedirectHandler, Request

BASE = 'http://127.0.0.1:8080'

class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args): return None

class TokenParser(HTMLParser):
    token = None
    def handle_starttag(self, tag, attrs):
        a = dict(attrs)
        if tag == 'input' and a.get('name') == '_csrf': self.token = a['value']

class Session:
    def __init__(self): self.opener = build_opener(HTTPCookieProcessor(CookieJar()), NoRedirect())
    def request(self, path, data=None, method=None):
        raw = urlencode(data).encode() if data is not None else None
        accept = 'application/json' if path.startswith('/api/') else 'text/html'
        req = Request(BASE + path, data=raw, method=method, headers={'Accept':accept})
        try: r = self.opener.open(req, timeout=10)
        except HTTPError as e: r = e
        return r.code, r.headers, r.read().decode()
    def token(self, path='/login'):
        status, _, html = self.request(path)
        assert status == 200, (path, status)
        parser = TokenParser(); parser.feed(html)
        assert parser.token, path
        return parser.token
    def login(self, name, password):
        status, headers, _ = self.request('/login', {'username':name, 'password':password, '_csrf':self.token()})
        assert status == 302 and headers['Location'].endswith('/books'), (status, headers.get('Location'))

def run():
    anonymous, reader, admin = Session(), Session(), Session()
    reader.login('user','user123'); admin.login('admin','admin123')
    suffix = uuid.uuid4().hex[:8]
    rows = []
    for path in ['/', '/books', '/admin', '/nowhere']:
        codes = [s.request(path)[0] for s in [anonymous, reader, admin]]
        expected = {'/':[200,200,200], '/books':[302,200,200], '/admin':[302,403,200], '/nowhere':[302,403,403]}[path]
        assert codes == expected, (path, codes)
        rows.append({'request':'GET '+path,'anonymous':codes[0],'user':codes[1],'admin':codes[2]})
    codes = []
    for name, s in [('anonymous',anonymous),('user',reader),('admin',admin)]:
        page = '/login' if name == 'anonymous' else '/books'
        data = {'title':'Matrix '+suffix,'author':'Lab Author','genre':'NOVEL','year':'2020','_csrf':s.token(page)}
        codes.append(s.request('/books',data)[0])
    assert codes == [302,403,302], codes
    rows.append({'request':'POST /books (valid CSRF)','anonymous':codes[0],'user':codes[1],'admin':codes[2]})
    token = admin.token('/books')
    book = {'title':'CSRF '+suffix,'author':'Lab Author','genre':'NOVEL','year':'2020'}
    missing = admin.request('/books',book)[0]
    valid = admin.request('/books',dict(book,_csrf=token))[0]
    assert (missing,valid)==(403,302), (missing,valid)
    no_login_csrf = Session().request('/login',{'username':'admin','password':'admin123'})[0]
    assert no_login_csrf == 403
    signup = Session()
    regname = 'reader_'+suffix
    data = {'username':regname,'password':'reader123','confirmPassword':'reader123','roles':'ADMIN','_csrf':signup.token('/register')}
    status, headers, _ = signup.request('/register',data)
    assert status==302 and headers['Location'].endswith('/login?registered')
    duplicate = Session()
    data['_csrf'] = duplicate.token('/register')
    status, _, html = duplicate.request('/register',data)
    assert status==200 and 'already registered' in html and 'reader123' not in html
    signup.login(regname,'reader123')
    assert signup.request('/books')[0]==200 and signup.request('/admin')[0]==403
    api = json.loads(admin.request('/api/books?size=100')[2])
    assert any(b['title']=='CSRF '+suffix for b in api['content'])
    for b in api['content']:
        if b['title'] in ['Matrix '+suffix, 'CSRF '+suffix]:
            assert admin.request('/api/books/'+str(b['id']), {'_csrf':admin.token('/books')}, 'DELETE')[0]==204
    logout_without = admin.request('/logout',{})[0]
    logout_with = admin.request('/logout',{'_csrf':admin.token('/books')})[0]
    assert (logout_without,logout_with)==(403,302)
    assert admin.request('/books')[0]==302
    result = {'access_matrix':rows, 'csrf':{'login_without_token':no_login_csrf,'authenticated_post_without_token':missing,'authenticated_post_with_token':valid,'field':'_csrf','token_prefix':token[:8]},
              'registration':{'username':regname,'duplicate_rejected':True,'cannot_self_assign_admin':True},
              'logout':{'without_csrf':logout_without,'with_csrf':logout_with},'result':'PASS'}
    output=Path('docs/lab10/http-results.json');output.parent.mkdir(parents=True,exist_ok=True)
    output.write_text(json.dumps(result,indent=2)+'\n')
    print(json.dumps(result,indent=2))

if __name__ == '__main__': run()
