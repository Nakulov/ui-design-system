// Расчёты Image без Figma API: недоступный адрес, вписывание символа, смещение картинки
// (docs/project/figma/render.md, «Изображение»).

/** Размер слоя или картинки. */
export type Size = { width: number; height: number };
/** Оси с размером `hug`: по ним символ не вписывается. */
export type Axes = { width: boolean; height: boolean };
/** Как картинка заполняет слой (contracts/components/image/definitions/remote/ImageScale.json). */
export type ImageScale = "fit" | "crop";
/** Положение картинки в слое (contracts/components/image/definitions/remote/ImageAlignment.json). */
export type ImageAlignment =
    | "topStart"
    | "topCenter"
    | "topEnd"
    | "centerStart"
    | "center"
    | "centerEnd"
    | "bottomStart"
    | "bottomCenter"
    | "bottomEnd";
/** `imageTransform` заливки-картинки: видимая доля картинки и её сдвиг по осям. */
export type ImageMatrix = [[number, number, number], [number, number, number]];
/** Символ растягивается по области (`fill`) или получает размер. */
export type IconFit = "fill" | Size;

/** Доли сдвига картинки по осям для положения. */
const SHARES: Record<ImageAlignment, [number, number]> = {
    topStart: [0, 0],
    topCenter: [0.5, 0],
    topEnd: [1, 0],
    centerStart: [0, 0.5],
    center: [0.5, 0.5],
    centerEnd: [1, 0.5],
    bottomStart: [0, 1],
    bottomCenter: [0.5, 1],
    bottomEnd: [1, 1],
};

const HOST = /^[a-z][a-z0-9+.-]*:\/\/([^/?#:]+)/iu;

/** Область квадратная с точностью до полпикселя: размеры слоёв Figma дробные. */
const SQUARE_TOLERANCE = 0.5;

/** Хост адреса в зарезервированном домене `.invalid` (RFC 2606): картинка заведомо недоступна (п. 4). */
export function isUnreachable(url: string): boolean {
    const host = HOST.exec(url)?.[1].toLowerCase();
    return host !== undefined && (host === "invalid" || host.endsWith(".invalid"));
}

/**
 * Вписывание символа `icon` в область корня без отступов `area` (п. 2): квадратная область при осях не `hug` —
 * `fill`; иначе масштаб с сохранением пропорций по осям не `hug`, не меньше 0,01; обе оси `hug` — собственный размер.
 */
export function iconFit(area: Size, icon: Size, hug: Axes): IconFit {
    if (hug.width && hug.height) return icon;
    if (!hug.width && !hug.height && Math.abs(area.width - area.height) < SQUARE_TOLERANCE) return "fill";
    const byWidth = hug.width ? Infinity : area.width / icon.width;
    const byHeight = hug.height ? Infinity : area.height / icon.height;
    const scale = Math.max(Math.min(byWidth, byHeight), 0.01);
    return { width: icon.width * scale, height: icon.height * scale };
}

/** Смещение картинки `picture` в слое `layer` по `scale` и `alignment` (строка `remote.alignment`). */
export function imageTransform(layer: Size, picture: Size, scale: ImageScale, alignment: ImageAlignment): ImageMatrix {
    const byWidth = layer.width / picture.width;
    const byHeight = layer.height / picture.height;
    const factor = scale === "fit" ? Math.min(byWidth, byHeight) : Math.max(byWidth, byHeight);
    const fractionX = layer.width / (picture.width * factor);
    const fractionY = layer.height / (picture.height * factor);
    const [shareX, shareY] = SHARES[alignment];
    return [
        [fractionX, 0, (1 - fractionX) * shareX],
        [0, fractionY, (1 - fractionY) * shareY],
    ];
}
