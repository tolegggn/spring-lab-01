"""Generate reviewable DOCX reports from Markdown, source listings and real evidence."""
from pathlib import Path
import re
from docx import Document
from docx.shared import Inches, Pt, RGBColor
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.enum.text import WD_ALIGN_PARAGRAPH
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]

def text(s):
    s = re.sub(r'\[([^]]+)\]\([^)]+\)', r'\1', s)
    return s.replace('**', '').replace('`', '')

def append_source_listings():
    report = ROOT/'docs/lab10/REPORT.md'
    marker = '<!-- GENERATED APPENDIX -->'
    base = report.read_text().split(marker)[0].rstrip()
    content = ['\n\n'+marker+'\n\n## Source listings\n']
    for name in [
        'src/main/java/kz/iitu/springlab/security/SecurityConfiguration.java',
        'src/main/java/kz/iitu/springlab/security/DatabaseUserDetailsService.java',
        'src/main/resources/db/migration/V5__security.sql',
        'src/main/java/kz/iitu/springlab/security/RegistrationService.java',
    ]:
        content.append(f'\n### {Path(name).name}\n\n```\n{(ROOT/name).read_text().rstrip()}\n```\n')
    for name in ['default-security.txt','bcrypt-experiment.txt','http-results.json','test-results.txt','browser-results.txt','restart-results.txt']:
        path = ROOT/'docs/lab10'/name
        if path.exists(): content.append(f'\n### Captured evidence: {name}\n\n```\n{path.read_text().rstrip()}\n```\n')
    report.write_text(base+''.join(content))

def document(source, target):
    doc=Document()
    section=doc.sections[0]
    section.page_width=Inches(8.2677); section.page_height=Inches(11.6929)
    section.top_margin=Inches(.7); section.bottom_margin=Inches(.7)
    section.left_margin=Inches(.7); section.right_margin=Inches(.7)
    normal=doc.styles['Normal']; normal.font.name='Calibri'; normal.font.size=Pt(10)
    normal.paragraph_format.space_after=Pt(6)
    normal.paragraph_format.line_spacing=1.1
    for level in ['Heading 1','Heading 2','Heading 3']:
        doc.styles[level].font.color.rgb=RGBColor.from_string('126B58')
        doc.styles[level].paragraph_format.keep_with_next=True
    lines=source.read_text().splitlines(); i=0; figure=0
    title=text(lines[0].lstrip('# '))
    lab=10 if 'lab10' in str(source) else 11
    doc.core_properties.title=title
    doc.core_properties.author='Tolegen Alikhan'
    doc.core_properties.subject='RWPSF 3305 · 2406-IS · Variant 2'
    for value,size,bold in [
        ('JSC International Information Technology University',14,True),
        ('Faculty of Business, Media and Management',11,False),
        ('Department of Information Systems',11,False),
        ('',11,False),
        ('RWPSF 3305',12,True),
        ('Web Application Development with Spring Framework',12,False),
        ('',11,False),
        (f'LABORATORY WORK No. {lab}',21,True),
        (title.split(' — ',1)[-1],16,True),
        ('',11,False),
        ('Prepared by: Tolegen Alikhan',12,False),
        ('Group: 2406-IS',12,False),
        ('Variant: 2',12,False),
        ('17 November 2026',12,False),
    ]:
        p=doc.add_paragraph(); p.alignment=WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.space_after=Pt(12)
        r=p.add_run(value);r.font.size=Pt(size);r.bold=bold
    doc.add_page_break()
    i=1
    while i<len(lines):
        line=lines[i]; i+=1
        if not line.strip() or line.startswith('<!--'): continue
        if line.startswith('**Tolegen Alikhan'): continue
        if line.startswith('```'):
            language=line.removeprefix('```').strip()
            code=[]
            while i<len(lines) and not lines[i].startswith('```'):
                code.append(lines[i]); i+=1
            i+=1
            # The rendered flow diagram already appears as a figure in the DOCX.
            if language=='mermaid': continue
            for value in code:
                p=doc.add_paragraph(); p.paragraph_format.space_after=Pt(0)
                r=p.add_run(value); r.font.name='Consolas'; r.font.size=Pt(8)
            doc.add_paragraph()
        elif line.startswith('|'):
            rows=[line]
            while i<len(lines) and lines[i].startswith('|'):
                rows.append(lines[i]); i+=1
            rows=[r for r in rows if not re.fullmatch(r'[|\s:-]+',r)]
            values=[[text(c.strip()) for c in r.strip().strip('|').split('|')] for r in rows]
            table=doc.add_table(rows=0,cols=max(map(len,values))); table.style='Light Shading Accent 1'
            for row in values:
                table_row=table.add_row()
                table_row._tr.get_or_add_trPr().append(OxmlElement('w:cantSplit'))
                cells=table_row.cells
                for cell, value in zip(cells,row):
                    cell.text=value
                    for p in cell.paragraphs:
                        for r in p.runs: r.font.size=Pt(9)
            table.rows[0]._tr.get_or_add_trPr().append(OxmlElement('w:tblHeader'))
            doc.add_paragraph()
        elif line.startswith('!['):
            m=re.match(r'!\[([^]]*)\]\(([^)]+)\)',line)
            if m:
                path=source.parent/m[2]
                if not path.exists(): raise FileNotFoundError(path)
                with Image.open(path) as im: width,height=im.size
                scale=min(6.7/width,8.2/height)
                doc.add_picture(str(path),width=Inches(width*scale))
                image_paragraph=doc.paragraphs[-1]
                image_paragraph.alignment=WD_ALIGN_PARAGRAPH.CENTER
                image_paragraph.paragraph_format.keep_with_next=True
                figure+=1
                caption=doc.add_paragraph(f'Figure {figure}. {m[1]}',style='Caption')
                caption.paragraph_format.keep_together=True
                caption.alignment=WD_ALIGN_PARAGRAPH.CENTER
        elif line.startswith('#'):
            m=re.match(r'^(#+) (.*)',line)
            if m: doc.add_heading(text(m[2]),level=min(len(m[1])-1,3))
        elif re.match(r'^\d+\. ',line):
            doc.add_paragraph(text(line))
        elif line.startswith('- '): doc.add_paragraph(text(line[2:]),style='List Bullet')
        else: doc.add_paragraph(text(line))
    footer=section.footer.paragraphs[0]
    footer.add_run('Tolegen Alikhan · 2406-IS  |  ')
    field=OxmlElement('w:fldSimple'); field.set(qn('w:instr'),'PAGE'); footer._p.append(field)
    target.parent.mkdir(parents=True,exist_ok=True); doc.save(target)
    # Read back the artifact to detect a broken ZIP/package or missing content.
    reopened=Document(target)
    assert len(reopened.paragraphs)>20 and len(reopened.inline_shapes)>0
    print(target.relative_to(ROOT), 'paragraphs=',len(reopened.paragraphs),'figures=',len(reopened.inline_shapes))

if __name__=='__main__':
    append_source_listings()
    for lab in [10,11]:
        document(ROOT/f'docs/lab{lab}/REPORT.md',ROOT/f'docs/lab{lab}/Lab{lab}_Report_Tolegen_Alikhan_2406-IS.docx')
