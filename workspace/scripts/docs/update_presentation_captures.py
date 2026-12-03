#!/usr/bin/env python3
"""Replace only application-interface pictures in the four GR09 presentations."""
import argparse
import copy
import posixpath
import re
import struct
from pathlib import Path
from zipfile import ZipFile

from lxml import etree

ROOT = Path(__file__).resolve().parent.parent
NS = {
    'a': 'http://schemas.openxmlformats.org/drawingml/2006/main',
    'p': 'http://schemas.openxmlformats.org/presentationml/2006/main',
    'r': 'http://schemas.openxmlformats.org/officeDocument/2006/relationships',
    'rel': 'http://schemas.openxmlformats.org/package/2006/relationships',
}


def unique(paths, label):
    paths = [p for p in paths if not p.name.startswith('~$') and '.updated.' not in p.name]
    if len(paths) != 1:
        raise ValueError(f'Expected one {label}: {paths}')
    return paths[0]


def png_size(data):
    if data[:8] != b'\x89PNG\r\n\x1a\n':
        raise ValueError('Expected a PNG screenshot')
    return struct.unpack('>II', data[16:24])


def picture_sources(project_folder):
    captures = project_folder / '05. DOCUMENTACION' / '01. MANUAL TECNICO' / 'Capturas'
    console = captures / 'RecorridoConsola.png'
    desktop_login = captures / 'InterfazInicioSesion.png'
    web_login = captures / 'InterfazWeb.png'

    for source in (console, desktop_login):
        if not source.is_file():
            raise FileNotFoundError(source)

    if not web_login.is_file():
        raise FileNotFoundError(web_login)

    return {
        18: {1: console},
        26: {1: desktop_login},
        28: {2: desktop_login},
        31: {1: desktop_login},
        34: {2: web_login},
        36: {2: web_login},
    }


def add_mobile_slide(archive, mobile_capture):
    """Add a mobile screenshot using a copy of the existing mobile-section layout."""
    slide_parts = [
        name for name in archive.namelist()
        if re.fullmatch(r'ppt/slides/slide\d+\.xml', name)
    ]
    new_number = max(int(re.search(r'slide(\d+)\.xml$', name).group(1)) for name in slide_parts) + 1
    new_slide = f'ppt/slides/slide{new_number}.xml'
    new_slide_rels = f'ppt/slides/_rels/slide{new_number}.xml.rels'

    slide = etree.fromstring(archive.read('ppt/slides/slide39.xml'))
    relationships = etree.fromstring(archive.read('ppt/slides/_rels/slide39.xml.rels'))
    picture_template_slide = etree.fromstring(archive.read('ppt/slides/slide26.xml'))
    pictures = picture_template_slide.xpath('.//p:pic', namespaces=NS)
    if len(pictures) != 1:
        raise ValueError('Slide 26 must contain exactly one picture template')
    picture = copy.deepcopy(pictures[0])
    sp_tree = slide.find(f'{{{NS["p"]}}}cSld/{{{NS["p"]}}}spTree')
    if sp_tree is None:
        raise ValueError('Slide 39 has no shape tree')
    for old_picture in slide.xpath('.//p:pic', namespaces=NS):
        old_picture.getparent().remove(old_picture)
    for rel in list(relationships):
        if rel.get('Type', '').endswith('/image'):
            relationships.remove(rel)

    mobile_image = mobile_capture.read_bytes()
    image_width, image_height = png_size(mobile_image)
    media_items = [name for name in archive.namelist() if re.fullmatch(r'ppt/media/image\d+\.png', name)]
    media_number = max((int(re.search(r'image(\d+)\.png$', name).group(1)) for name in media_items), default=0) + 1
    media_name = f'image{media_number}.png'

    relation_numbers = [
        int(match.group(1)) for rel in relationships
        if (match := re.fullmatch(r'rId(\d+)', rel.get('Id', '')))
    ]
    image_relation_id = f'rId{max(relation_numbers, default=0) + 1}'
    image_relationship = etree.SubElement(relationships, f'{{{NS["rel"]}}}Relationship')
    image_relationship.set('Id', image_relation_id)
    image_relationship.set(
        'Type', 'http://schemas.openxmlformats.org/officeDocument/2006/relationships/image'
    )
    image_relationship.set('Target', f'../media/{media_name}')
    picture.xpath('.//a:blip', namespaces=NS)[0].set(f'{{{NS["r"]}}}embed', image_relation_id)

    picture_properties = picture.xpath('./p:nvPicPr/p:cNvPr', namespaces=NS)[0]
    existing_shape_ids = [
        int(value) for value in slide.xpath('.//p:cNvPr/@id', namespaces=NS) if value.isdigit()
    ]
    picture_properties.set('id', str(max(existing_shape_ids, default=0) + 1))
    picture_properties.set('name', 'Interfaz móvil EurekaBank')
    picture_properties.set('descr', 'Captura real de la interfaz del cliente móvil EurekaBank')
    transform = picture.xpath('./p:spPr/a:xfrm', namespaces=NS)
    if len(transform) != 1:
        raise ValueError('Slide 26 picture has no transform')
    off = transform[0].find(f'{{{NS["a"]}}}off')
    ext = transform[0].find(f'{{{NS["a"]}}}ext')
    if off is None or ext is None:
        raise ValueError('Slide 26 picture has an incomplete transform')

    emu = 914400
    max_height = 4.48 * emu
    max_width = 5.4 * emu
    scale = min(max_height / image_height, max_width / image_width)
    width = round(image_width * scale)
    height = round(image_height * scale)
    content_left, content_width = 0.64 * emu, 9.22 * emu
    off.set('x', str(round(content_left + (content_width - width) / 2)))
    off.set('y', str(round(2.76 * emu)))
    ext.set('cx', str(width))
    ext.set('cy', str(height))
    for crop in picture.xpath('./p:blipFill/a:srcRect', namespaces=NS):
        crop.getparent().remove(crop)

    replacement = '2.8 CLIENTE MÓVIL · Android/MAUI: pantalla de acceso.'
    changed_title = False
    for shape in slide.xpath('.//p:sp', namespaces=NS):
        text_nodes = shape.xpath('.//a:t', namespaces=NS)
        if any((node.text or '').startswith('1. CLIENTE MÓVIL') for node in text_nodes):
            matching = next(node for node in text_nodes if (node.text or '').startswith('1. CLIENTE MÓVIL'))
            matching.text = replacement
            changed_title = True
            break
    if not changed_title:
        raise ValueError('Could not find the mobile heading on slide 39')

    sp_tree.append(picture)
    slide.find(f'{{{NS["p"]}}}cSld').set('name', 'Cliente móvil · interfaz')
    slide_xml = etree.tostring(slide, xml_declaration=True, encoding='UTF-8', standalone=True)
    rels_xml = etree.tostring(relationships, xml_declaration=True, encoding='UTF-8', standalone=True)

    presentation_name = 'ppt/presentation.xml'
    presentation_rels_name = 'ppt/_rels/presentation.xml.rels'
    presentation = etree.fromstring(archive.read(presentation_name))
    presentation_rels = etree.fromstring(archive.read(presentation_rels_name))
    rel_targets = {
        rel.get('Id'): posixpath.normpath(posixpath.join('ppt', rel.get('Target')))
        for rel in presentation_rels
        if rel.get('Type', '').endswith('/slide')
    }
    slide_list = presentation.find(f'{{{NS["p"]}}}sldIdLst')
    if slide_list is None:
        raise ValueError('Presentation has no slide order list')

    conclusion_index = None
    for index, slide_id in enumerate(slide_list):
        target = rel_targets.get(slide_id.get(f'{{{NS["r"]}}}id'))
        if target and target in archive.namelist():
            candidate = etree.fromstring(archive.read(target))
            text = ' '.join(candidate.xpath('.//a:t/text()', namespaces=NS))
            if 'Conclusiones' in text:
                conclusion_index = index
                break
    if conclusion_index is None:
        raise ValueError('Could not locate the conclusions slide for mobile-slide insertion')

    relation_numbers = [
        int(match.group(1)) for rel in presentation_rels
        if (match := re.fullmatch(r'rId(\d+)', rel.get('Id', '')))
    ]
    new_relation_id = f'rId{max(relation_numbers, default=0) + 1}'
    slide_ids = [int(item.get('id')) for item in slide_list if item.get('id', '').isdigit()]
    new_slide_id = str(max(slide_ids, default=255) + 1)
    mobile_slide_id = etree.Element(f'{{{NS["p"]}}}sldId')
    mobile_slide_id.set('id', new_slide_id)
    mobile_slide_id.set(f'{{{NS["r"]}}}id', new_relation_id)
    slide_list.insert(conclusion_index, mobile_slide_id)

    rel_ns = NS['rel']
    presentation_relation = etree.SubElement(presentation_rels, f'{{{rel_ns}}}Relationship')
    presentation_relation.set('Id', new_relation_id)
    presentation_relation.set(
        'Type', 'http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide'
    )
    presentation_relation.set('Target', f'slides/slide{new_number}.xml')

    content_types_name = '[Content_Types].xml'
    content_types = etree.fromstring(archive.read(content_types_name))
    override_tag = '{http://schemas.openxmlformats.org/package/2006/content-types}Override'
    if not any(item.get('PartName') == f'/ppt/slides/slide{new_number}.xml' for item in content_types):
        override = etree.SubElement(content_types, override_tag)
        override.set('PartName', f'/ppt/slides/slide{new_number}.xml')
        override.set(
            'ContentType',
            'application/vnd.openxmlformats-officedocument.presentationml.slide+xml'
        )

    return {
        new_slide: slide_xml,
        new_slide_rels: rels_xml,
        f'ppt/media/{media_name}': mobile_image,
        presentation_name: etree.tostring(
            presentation, xml_declaration=True, encoding='UTF-8', standalone=True
        ),
        presentation_rels_name: etree.tostring(
            presentation_rels, xml_declaration=True, encoding='UTF-8', standalone=True
        ),
        content_types_name: etree.tostring(
            content_types, xml_declaration=True, encoding='UTF-8', standalone=True
        ),
    }


def relationship_target(slide_name, rid, relationships):
    matches = [
        rel for rel in relationships
        if rel.get('Id') == rid and rel.get('Type', '').endswith('/image')
    ]
    if len(matches) != 1 or matches[0].get('TargetMode') == 'External':
        raise ValueError(f'Could not resolve an internal image relationship {rid} in {slide_name}')
    return posixpath.normpath(posixpath.join(posixpath.dirname(slide_name), matches[0].get('Target')))


def image_relationship_users(archive, image_name):
    users = []
    for name in archive.namelist():
        if not re.fullmatch(r'ppt/slides/_rels/slide\d+\.xml\.rels', name):
            continue
        rels = etree.fromstring(archive.read(name))
        for rel in rels:
            if rel.get('Type', '').endswith('/image') and rel.get('TargetMode') != 'External':
                target = posixpath.normpath(posixpath.join('ppt/slides', rel.get('Target')))
                if target == image_name:
                    users.append(name)
    return users


def replace_picture(archive, slide_number, picture_number, source):
    slide_name = f'ppt/slides/slide{slide_number}.xml'
    rel_name = f'ppt/slides/_rels/slide{slide_number}.xml.rels'
    xml = etree.fromstring(archive.read(slide_name))
    relationships = etree.fromstring(archive.read(rel_name))
    pictures = xml.xpath('.//p:pic', namespaces=NS)
    if len(pictures) < picture_number:
        raise ValueError(
            f'{slide_name}: picture {picture_number} does not exist '
            f'(found {len(pictures)} pictures)'
        )

    pic = pictures[picture_number - 1]
    blips = pic.xpath('.//a:blip', namespaces=NS)
    if len(blips) != 1:
        raise ValueError(f'{slide_name} picture {picture_number}: expected one image reference')
    rid = blips[0].get(f'{{{NS["r"]}}}embed')
    image_name = relationship_target(slide_name, rid, relationships)
    if not image_name.startswith('ppt/media/') or not image_name.lower().endswith('.png'):
        raise ValueError(f'Expected an unshared PNG media item in {slide_name}: {image_name}')
    users = image_relationship_users(archive, image_name)
    if users != [rel_name]:
        raise ValueError(f'Refusing to change shared media {image_name}; referenced by {users}')

    image = source.read_bytes()
    width, height = png_size(image)

    # Keep the original picture's bounding box, scale the new capture to fit it,
    # and center it. This avoids changing the layout or distorting screenshots.
    xfrm = pic.xpath('./p:spPr/a:xfrm', namespaces=NS)
    if len(xfrm) != 1:
        raise ValueError(f'{slide_name} picture {picture_number}: missing picture transform')
    off = xfrm[0].find(f'{{{NS["a"]}}}off')
    ext = xfrm[0].find(f'{{{NS["a"]}}}ext')
    if off is None or ext is None:
        raise ValueError(f'{slide_name} picture {picture_number}: incomplete picture transform')
    x, y, cx, cy = map(int, (off.get('x'), off.get('y'), ext.get('cx'), ext.get('cy')))
    scale = min(cx / width, cy / height)
    new_cx, new_cy = round(width * scale), round(height * scale)
    off.set('x', str(x + (cx - new_cx) // 2))
    off.set('y', str(y + (cy - new_cy) // 2))
    ext.set('cx', str(new_cx))
    ext.set('cy', str(new_cy))
    for crop in pic.xpath('./p:blipFill/a:srcRect', namespaces=NS):
        crop.getparent().remove(crop)

    slide_xml = etree.tostring(xml, xml_declaration=True, encoding='UTF-8', standalone=True)
    return image_name, image, slide_name, slide_xml


def update(project_number):
    project_folder = unique(ROOT.glob(f'TG.1.{project_number}.*'), f'project {project_number}')
    presentation_dir = project_folder / '05. DOCUMENTACION' / '02. PRESENTACION'
    presentation = unique(presentation_dir.glob('*.pptx'), f'presentation {project_number}')
    destination = presentation.with_name(presentation.stem + '.updated.pptx')
    sources = picture_sources(project_folder)
    capture_dir = project_folder / '05. DOCUMENTACION' / '01. MANUAL TECNICO' / 'Capturas'
    mobile_capture = capture_dir / 'InterfazMovil.png'
    if not mobile_capture.is_file():
        mobile_capture = capture_dir / 'InterfazMovilInicioSesion.png'

    replacements = {}
    additional_entries = {}
    with ZipFile(presentation) as original:
        for slide_number, pictures in sources.items():
            for picture_number, source in pictures.items():
                image_name, image, slide_name, slide_xml = replace_picture(
                    original, slide_number, picture_number, source
                )
                replacements[image_name] = image
                replacements[slide_name] = slide_xml

        mobile_slide = None
        if mobile_capture.is_file():
            mobile_slide = add_mobile_slide(original, mobile_capture)
            original_names = set(original.namelist())
            for name, data in mobile_slide.items():
                if name in original_names:
                    replacements[name] = data
                else:
                    additional_entries[name] = data

        with ZipFile(destination, 'w') as updated:
            for info in original.infolist():
                updated.writestr(info, replacements.get(info.filename, original.read(info.filename)))
            for name, data in additional_entries.items():
                updated.writestr(name, data)

    changed = ', '.join(
        f'{slide}[{",".join(map(str, pictures))}]'
        for slide, pictures in sources.items()
    )
    message = f'{destination.relative_to(ROOT)}: replaced interface pictures on slides {changed}'
    if mobile_slide:
        message += ' and inserted a mobile-interface slide before conclusions'
    else:
        message += '; mobile interface capture not available, so no mobile slide was added'
    print(message)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--project', choices=['1', '2', '3', '4'])
    args = parser.parse_args()
    for number in ([args.project] if args.project else ['1', '2', '3', '4']):
        update(number)


if __name__ == '__main__':
    main()
