import { Component, Input, OnChanges, ElementRef, ViewChild, AfterViewInit, ChangeDetectionStrategy } from '@angular/core';
import { ICONS } from './react-icons.data';

// SVG attributes that must keep their original casing (camelCase)
const SVG_CAMEL_CASE_ATTRS = new Set([
  'viewBox', 'viewbox', 'preserveAspectRatio', 'clipPath', 'clipRule',
  'strokeWidth', 'strokeLinecap', 'strokeLinejoin', 'strokeDasharray',
  'strokeDashoffset', 'floodColor', 'floodOpacity', 'lightingColor',
  'stopColor', 'stopOpacity', 'fillRule', 'fillOpacity', 'colorInterpolation',
  'colorInterpolationFilters', 'colorRendering', 'dominantBaseline',
  'pointerEvents', 'shapeRendering', 'textAnchor', 'textRendering',
  'xChannelSelector', 'yChannelSelector', 'tableValues'
]);

@Component({
  selector: 'ri-icon',
  template: `<span #iconHost class="ri-icon-inline"></span>`,
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: [`
    :host {
      display: inline-flex;
      align-items: center;
      vertical-align: middle;
      line-height: 0;
      color: inherit;
    }
    :host ::ng-deep .ri-icon-inline {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      line-height: 0;
    }
    :host ::ng-deep .ri-icon-inline svg {
      display: block;
      width: 1em;
      height: 1em;
    }
  `]
})
export class RiIconComponent implements OnChanges {
  @Input() name: string = '';
  @Input() size: string = '1em';

  @ViewChild('iconHost', { static: true }) iconHost!: ElementRef<HTMLSpanElement>;

  constructor() {}

  ngOnChanges(): void {
    this.renderIcon();
  }

  ngAfterViewInit(): void {
    this.renderIcon();
  }

  private renderIcon(): void {
    if (!this.iconHost) return;
    const data = ICONS[this.name];
    if (!data) {
      this.iconHost.nativeElement.innerHTML = '';
      return;
    }

    const attrs = this.buildAttrsString(data.attr);
    const children = (data.child || []).map((c: any) => {
      const childAttrs = this.buildAttrsString(c.attr);
      return `<${c.tag} ${childAttrs}></${c.tag}>`;
    }).join('');

    const svgHtml = `<svg xmlns="http://www.w3.org/2000/svg" ${attrs} width="${this.size}" height="${this.size}" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${children}</svg>`;

    this.iconHost.nativeElement.innerHTML = svgHtml;
  }

  private buildAttrsString(obj: any): string {
    if (!obj) return '';
    return Object.entries(obj)
      .map(([k, v]) => {
        let attrName: string;
        // Keep SVG-specific camelCase attributes as-is
        if (SVG_CAMEL_CASE_ATTRS.has(k)) {
          attrName = k;
        } else {
          attrName = k.replace(/([A-Z])/g, '-$1').toLowerCase();
        }
        return `${attrName}="${v}"`;
      })
      .join(' ');
  }
}
